/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.tracker;

import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.data.renderer.RenderPipeline;
import kr.toxicity.model.api.nms.AnimationBundler;
import kr.toxicity.model.api.nms.PlayerChannelHandler;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Coordinates animation ticking and packet dispatching for a tracker.
 * <p>
 * Manages animation frame updates via the {@link RenderPipeline}, broadcasting animation packets
 * to viewing players and handling isolated per-player animation overrides with reference counting.
 * </p>
 * <p>Example:</p>
 * <pre>{@code
 * TrackerAnimationTicker ticker = new TrackerAnimationTicker(pipeline);
 * ticker.tick();
 * }</pre>
 *
 * @since 3.7.0
 */
final class TrackerAnimationTicker {

    private final RenderPipeline pipeline;
    private final Reference2ObjectMap<PlayerChannelHandler, PlayerState> playerState = new Reference2ObjectOpenHashMap<>();
    private final Set<PlayerChannelHandler> viewedPlayers = new HashSet<>();
    private final KeyframeRuntimeContext context;

    private final Map<UUID, PerPlayerCache> perPlayerAnimationCache = new ConcurrentHashMap<>();
    private AnimationBundler animationBundler;

    private boolean pendingAnimation;
    private final Map<UUID, PerPlayerCache> pendingPlayerAnimation = new HashMap<>();

    /**
     * Constructs a new animation ticker.
     *
     * @param pipeline the render pipeline
     * @param context the keyframe runtime context
     * @since 3.7.0
     */
    TrackerAnimationTicker(
        @NotNull RenderPipeline pipeline,
        @NotNull KeyframeRuntimeContext context
    ) {
        this.pipeline = Objects.requireNonNull(pipeline, "pipeline");
        this.context = context;
        this.animationBundler = pipeline.createAnimationBundler();
    }

    void tick() {
        animationTick();
        if (recalculateViewedPlayers()) send();
    }

    private void animationTick() {
        pendingAnimation = pipeline.tick();
        pendingPlayerAnimation.clear();

        if (perPlayerAnimationCache.isEmpty()) return;
        for (PerPlayerCache value : perPlayerAnimationCache.values()) {
            if (value.tick()) pendingPlayerAnimation.put(value.uuid, value);
        }
    }

    private boolean recalculateViewedPlayers() {
        var viewFilter = pipeline.viewFilter();
        viewedPlayers.clear();
        pipeline.forEachAllPlayer(channel -> {
            var base = channel.base();
            var state = playerState.computeIfAbsent(channel, _ -> new PlayerState());
            var before = state.isSeeing;
            var after = state.isSeeing = viewFilter.test(base.platform());
            if (after) {
                viewedPlayers.add(channel);
                if (!before) forceUpdateToIfNeeded(channel);
            }
        });
        return !viewedPlayers.isEmpty();
    }

    void send() {
        sendGlobalAnimation();
        sendPerPlayerAnimation();
    }

    void forceUpdateToIfNeeded(@NotNull PlayerChannelHandler channel) {
        if (hasPendingAnimation(channel.uuid())) return;
        forceUpdateTo(channel);
    }

    void forceUpdateTo(@NotNull PlayerChannelHandler channel) {
        var uuid = channel.uuid();
        forceUpdateTo(perPlayerAnimationCache.containsKey(uuid) ? uuid : null, channel);
    }

    private void forceUpdateTo(@Nullable UUID uuid, @NotNull PlayerChannelHandler channel) {
        var bundler = pipeline.createBundler();
        pipeline.forEach(bone -> bone.forceTransformation(uuid, bundler));
        bundler.send(channel);
    }

    private void sendGlobalAnimation() {
        if (!pendingAnimation) return;
        pipeline.send(context, animationBundler);
        if (animationBundler.isNotEmpty()) {
            viewedPlayers.forEach(channel -> {
                if (!perPlayerAnimationCache.containsKey(channel.uuid())) animationBundler.send(channel);
            });
            animationBundler = pipeline.createAnimationBundler();
        }
    }

    private void sendPerPlayerAnimation() {
        if (pendingPlayerAnimation.isEmpty()) return;
        pendingPlayerAnimation.values().forEach(PerPlayerCache::send);
    }

    boolean hasPendingAnimation(@NotNull UUID uuid) {
        return perPlayerAnimationCache.containsKey(uuid) ? pendingPlayerAnimation.containsKey(uuid) : pendingAnimation;
    }

    /**
     * Increments the reference count of active per-player animations for the specified player.
     * <p>
     * If this is the first animation registered for the player, {@code startConsumer} is invoked.
     * </p>
     *
     * @param uuid the unique identifier of the player
     * @param startConsumer the callback invoked when the per-player animation starts
     * @since 3.7.0
     */
    void countAdd(@NotNull UUID uuid, @NotNull Consumer<PlayerChannelHandler> startConsumer) {
        perPlayerAnimationCache
            .computeIfAbsent(uuid, PerPlayerCache::new)
            .add(startConsumer);
    }

    /**
     * Decrements the reference count of active per-player animations for the specified player.
     * <p>
     * If no active animations remain for the player, cached entries are removed,
     * bone transformations are forcibly synchronized, and {@code endConsumer} is invoked.
     * </p>
     *
     * @param uuid the unique identifier of the player
     * @param endConsumer the callback invoked when the per-player animation ends
     * @since 3.7.0
     */
    void countRemove(@NotNull UUID uuid, @NotNull Consumer<PlayerChannelHandler> endConsumer) {
        var get = perPlayerAnimationCache.get(uuid);
        if (get != null) get.remove(endConsumer);
    }

    private static final class PlayerState {
        boolean isSeeing;
    }

    @RequiredArgsConstructor
    private final class PerPlayerCache {
        private final UUID uuid;
        private final AtomicInteger counter = new AtomicInteger();
        private AnimationBundler bundler = pipeline.createAnimationBundler();

        private @NotNull Optional<PlayerChannelHandler> channel() {
            return Optional.ofNullable(pipeline.channel(uuid));
        }

        public void add(@NotNull Consumer<PlayerChannelHandler> consumer) {
            if (counter.getAndIncrement() == 0) {
                channel().ifPresent(consumer);
            }
        }

        private boolean tick() {
            return pipeline.tick(uuid);
        }

        public void remove(@NotNull Consumer<PlayerChannelHandler> consumer) {
            if (counter.decrementAndGet() == 0) {
                perPlayerAnimationCache.remove(uuid);
                channel().ifPresent(channel -> {
                    forceUpdateToIfNeeded(channel);
                    consumer.accept(channel);
                });
            }
        }

        private void send() {
            pipeline.send(context, uuid, bundler);
            if (bundler.isNotEmpty()) {
                channel().ifPresent(bundler::send);
                bundler = pipeline.createAnimationBundler();
            }
        }
    }
}
