/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.tracker;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.animation.AnimationStateHandler;
import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.bone.BoneMovement;
import kr.toxicity.model.api.bone.BoneName;
import kr.toxicity.model.api.bone.BoneTags;
import kr.toxicity.model.api.bone.RenderedBone;
import kr.toxicity.model.api.config.DebugConfig;
import kr.toxicity.model.api.data.blueprint.BlueprintAnimation;
import kr.toxicity.model.api.data.renderer.ModelRenderer;
import kr.toxicity.model.api.data.renderer.RenderPipeline;
import kr.toxicity.model.api.data.renderer.RenderSource;
import kr.toxicity.model.api.entity.BaseEntity;
import kr.toxicity.model.api.event.*;
import kr.toxicity.model.api.event.hitbox.HitBoxEvent;
import kr.toxicity.model.api.nms.*;
import kr.toxicity.model.api.platform.PlatformLocation;
import kr.toxicity.model.api.platform.PlatformPlayer;
import kr.toxicity.model.api.script.TimeScript;
import kr.toxicity.model.api.util.*;
import kr.toxicity.model.api.util.function.BonePredicate;
import kr.toxicity.model.api.util.function.FloatSupplier;
import lombok.Getter;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.*;
import java.util.stream.Stream;

/**
 * Represents the core controller for a specific model instance.
 * <p>
 * A Tracker manages the lifecycle, rendering, animation, and player interaction of a model.
 * It coordinates with the {@link RenderPipeline} to update bone positions and send packets to players.
 * </p>
 *
 * @since 1.15.2
 */
public sealed abstract class Tracker implements AutoCloseable permits EntityTracker, DummyTracker {

    private static final ScheduledExecutorService EXECUTOR = Executors.newScheduledThreadPool(Runtime.getRuntime().availableProcessors() * 2, new ThreadFactory() {

        private final AtomicInteger integer = new AtomicInteger();

        @Override
        public Thread newThread(Runnable r) {
            var thread = new Thread(r);
            thread.setDaemon(true);
            thread.setName("BetterModel-Worker-" + integer.getAndIncrement());
            thread.setUncaughtExceptionHandler((t, e) -> LogUtil.handleException("Exception has occurred in " + t.getName(), e));
            return thread;
        }
    });
    /**
     * The interval in milliseconds between tracker ticks, matching one Minecraft tick.
     * @since 1.15.2
     */
    public static final int TRACKER_TICK_INTERVAL = 50;

    /**
     * The render pipeline that owns this tracker’s bones and viewers.
     */
    @Getter
    protected final RenderPipeline pipeline;
    private long frame = 0;
    private final Queue<Runnable> queuedTask = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean tickPause = new AtomicBoolean();
    private final AtomicBoolean isClosed = new AtomicBoolean();
    private final AtomicBoolean readyForForceUpdate = new AtomicBoolean();
    private final AtomicBoolean forRemoval = new AtomicBoolean();
    private final AtomicBoolean firstStart = new AtomicBoolean();
    /**
     * The options supplied when constructing this tracker.
     */
    protected final TrackerModifier modifier;
    private final TrackerAnimationTicker animationTicker;
    private final TrackerBundlerSet bundlerSet;
    private final FloatSupplier heightSupplier = FunctionUtil.throttleTickFloat(TRACKER_TICK_INTERVAL, new FloatSupplier() {

        private final BoneMovement heightCache = new BoneMovement();

        @Override
        public float getAsFloat() {
            return (float) pipeline
                .stream()
                .filter(bone -> bone.name().tagged(BoneTags.HEAD, BoneTags.HEAD_WITH_CHILDREN))
                .mapToDouble(bone -> bone.hitBoxPosition(heightCache).y)
                .max()
                .orElse(0F);
        }
    });
    private final AnimationStateHandler<TimeScript> scriptProcessor = new AnimationStateHandler<>(
        TimeScript.EMPTY,
        (b, _) -> {
            if (b == null) return;
            if (b.isSync()) {
                location().task(() -> b.accept(this));
            } else b.accept(this);
        }
    );
    private volatile @Nullable ScheduledFuture<?> task;
    /**
     * The strategy used to derive model rotation.
     */
    protected ModelRotator rotator = ModelRotator.YAW;
    /**
     * The strategy used to derive model scale.
     */
    protected ModelScaler scaler = ModelScaler.entity();
    private Supplier<ModelRotation> rotationSupplier = () -> ModelRotation.EMPTY;
    private BiConsumer<Tracker, TrackerCloseReason> closeEventHandler = (t, r) -> EventUtil.call(CloseTrackerEvent.class, () -> new CloseTrackerEvent(t, r));

    private final KeyframeRuntimeContext keyframeContext;
    private volatile List<Consumer<TrackerBundlerSet>> tickHandlers = new ObjectArrayList<>();
    private @Nullable BiConsumer<Tracker, PlatformPlayer> perPlayerHandler = null;

    /**
     * Creates a new tracker with the context used for runtime animation evaluation.
     * The tracker retains the supplied context.
     *
     * <pre>{@code
     * // Inside an entity tracker constructor
     * super(pipeline, modifier, registry.keyframeContext);
     * }</pre>
     *
     * @param pipeline the render pipeline
     * @param modifier the tracker modifier
     * @param keyframeContext the runtime context for this tracker's Molang queries
     * @since 3.7.0
     */
    public Tracker(RenderPipeline pipeline, TrackerModifier modifier, KeyframeRuntimeContext keyframeContext) {
        this.pipeline = pipeline;
        this.modifier = modifier;
        this.keyframeContext = keyframeContext;
        this.animationTicker = new TrackerAnimationTicker(pipeline, this.keyframeContext);
        this.bundlerSet = new TrackerBundlerSet(pipeline);
        if (modifier.sightTrace()) pipeline.addViewFilter(p -> EntityProperty.of(p.base()).canSee(location()));
        frame(set -> {
            if (readyForForceUpdate.compareAndSet(true, false)) pipeline.forEach(b -> b.dirtyUpdate(set.dataBundler()));
        });
        tick(set -> pipeline.rotate(
            rotation(),
            set.tickBundler()
        ));
        tick(_ -> {
            var perPlayer = perPlayerHandler;
            if (perPlayer != null) pipeline.forEachNonHidePlayer(p -> perPlayer.accept(this, p.player()));
        });
        pipeline.spawnPacketHandler(_ -> start());
        pipeline.eventDispatcher().handleStateCreate((_, uuid) -> animationTicker.countAdd(
            uuid,
            channel -> EventUtil.call(PlayerPerAnimationStartEvent.class, () -> new PlayerPerAnimationStartEvent(this, channel.player())))
        );
        pipeline.eventDispatcher().handleStateRemove((_, uuid) -> animationTicker.countRemove(
            uuid,
            channel -> EventUtil.call(PlayerPerAnimationEndEvent.class, () -> new PlayerPerAnimationEndEvent(this, channel.player()))
        ));
        LogUtil.debug(DebugConfig.DebugOption.TRACKER, () -> getClass().getSimpleName() + " tracker created: " + name());
        pipeline.getSource().completeContext().thenAccept(context -> {
            if (pipeline.matchTree(bone -> bone.updateItem(context))) forceUpdate(true);
        });
    }

    /**
     * Checks if the tracker's update task is currently scheduled.
     *
     * @return true if scheduled, false otherwise
     * @since 1.15.2
     */
    public boolean isScheduled() {
        return isScheduled(task);
    }

    private static boolean isScheduled(@Nullable ScheduledFuture<?> currentTask) {
        return currentTask != null && !currentTask.isCancelled();
    }

    private void start() {
        if (isScheduled()) return;
        synchronized (this) {
            if (isScheduled()) return;
            if (firstStart.compareAndSet(false, true)) {
                TrackerBuiltInAnimation.play(this);
            }
            tick();
            task = EXECUTOR.scheduleAtFixedRate(() -> {
                if (playerCount() == 0 && !forRemoval.get()) {
                    shutdown();
                    return;
                }
                frame++;
                tick();
            }, TRACKER_TICK_INTERVAL, TRACKER_TICK_INTERVAL, TimeUnit.MILLISECONDS);
            LogUtil.debug(DebugConfig.DebugOption.TRACKER, () -> getClass().getSimpleName() + " scheduler started: " + name());
        }
    }

    private void shutdown() {
        if (!isScheduled()) return;
        synchronized (this) {
            var currentTask = task;
            if (!isScheduled(currentTask)) return;
            currentTask.cancel(true);
            task = null;
            frame = 0;
            LogUtil.debug(DebugConfig.DebugOption.TRACKER, () -> getClass().getSimpleName() + " scheduler shutdown: " + name());
        }
    }

    /**
     * Runs queued work before advancing animations and invoking tick handlers.
     */
    private void tick() {
        Runnable task;
        while ((task = queuedTask.poll()) != null) task.run();
        animationTick();
        tickHandlers.forEach(handler -> {
            try {
                handler.accept(bundlerSet);
            } catch (Throwable throwable) {
                LogUtil.handleException("Ticking this tracker has been failed: " + name(), throwable);
            }
        });
        bundlerSet.send();
    }

    private synchronized void animationTick() {
        if (tickPause.get()) return; // Pause
        scriptProcessor.tick();
        animationTicker.tick();
    }

    /**
     * Returns the current rotation of the model.
     *
     * @return the model rotation
     * @since 1.15.2
     */
    public ModelRotation rotation() {
        return rotator.apply(this, rotationSupplier.get());
    }

    /**
     * Sets the supplier for the base model rotation.
     *
     * @param supplier the rotation supplier
     * @since 1.15.2
     */
    public final void rotation(Supplier<ModelRotation> supplier) {
        this.rotationSupplier = Objects.requireNonNull(supplier);
    }

    /**
     * Sets the model rotator strategy.
     *
     * @param rotator the rotator strategy
     * @since 1.15.2
     */
    public final void rotator(ModelRotator rotator) {
        this.rotator = Objects.requireNonNull(rotator);
    }

    /**
     * Returns the model scaler.
     *
     * @return the scaler
     * @since 1.15.2
     */
    public ModelScaler scaler() {
        return scaler;
    }

    /**
     * Sets the model scaler.
     *
     * @param scaler the new scaler
     * @since 1.15.2
     */
    public void scaler(ModelScaler scaler) {
        this.scaler = Objects.requireNonNull(scaler);
    }

    /**
     * Schedules a task to run on the next tracker tick.
     *
     * @param runnable the task to run
     * @since 1.15.2
     */
    public void task(Runnable runnable) {
        queuedTask.add(Objects.requireNonNull(runnable));
    }

    /**
     * Registers a handler to run every 50 ms tracker tick.
     * <pre>{@code
     * tracker.frame(handler);
     * }</pre>
     *
     * @param handler the packet handler
     * @throws NullPointerException if the handler is null
     * @since 1.15.2
     */
    public synchronized void frame(Consumer<TrackerBundlerSet> handler) {
        Objects.requireNonNull(handler);
        var get = tickHandlers;
        if (!isScheduled()) {
            get.add(handler);
        } else {
            var newList = new ObjectArrayList<Consumer<TrackerBundlerSet>>(get.size() + 1);
            newList.addAll(get);
            newList.add(handler);
            tickHandlers = newList;
        }
    }
    /**
     * Registers a handler to run every tracker tick (50 ms).
     * <pre>{@code
     * tracker.tick(handler);
     * }</pre>
     *
     * @param handler the packet handler
     * @throws NullPointerException if the handler is null
     * @since 1.15.2
     */
    public void tick(Consumer<TrackerBundlerSet> handler) {
        schedule(1, handler);
    }

    /**
     * Registers a handler to run every tick for each visible player.
     *
     * @param perPlayerHandler the per-player handler
     * @since 1.15.2
     */
    public synchronized void perPlayerTick(BiConsumer<Tracker, PlatformPlayer> perPlayerHandler) {
        var previous = this.perPlayerHandler;
        this.perPlayerHandler = previous == null ? perPlayerHandler : previous.andThen(perPlayerHandler);
    }

    /**
     * Registers a handler to run every N Minecraft ticks.
     *
     * @deprecated use Tracker#schedule instead.
     * @param tick the interval in Minecraft ticks
     * @param handler the packet handler
     * @since 1.15.2
     */
    @Deprecated
    public void tick(long tick, Consumer<TrackerBundlerSet> handler) {
        schedule(tick, handler);
    }

    /**
     * Registers a periodic handler on the tracker's 50 ms tick schedule.
     * The handler runs when the tracker tick count is a multiple of the period.
     * <pre>{@code
     * tracker.schedule(20, handler); // Every second
     * }</pre>
     *
     * @param period the positive period in Minecraft ticks
     * @param handler the packet handler
     * @throws NullPointerException if the handler is null
     * @throws IllegalArgumentException if the period is zero or negative
     * @since 1.15.2
     */
    public void schedule(long period, Consumer<TrackerBundlerSet> handler) {
        Objects.requireNonNull(handler);
        if (period <= 0) throw new IllegalArgumentException("period cannot be <= 0");
        frame(period == 1 ? handler : set -> {
            if (frame % period == 0) handler.accept(set);
        });
    }

    /**
     * Returns the name of the model being tracked.
     *
     * @return the model name
     * @since 1.15.2
     */
    public String name() {
        return pipeline.name();
    }

    /**
     * Calculates the height of the model based on its head bone position.
     *
     * @return the height
     * @since 1.15.2
     */
    public double height() {
        return heightSupplier.getAsFloat();
    }

    /**
     * Checks if the tracker has been closed.
     *
     * @return true if closed, false otherwise
     * @since 1.15.2
     */
    public boolean isClosed() {
        return isClosed.get();
    }

    /**
     * Stops updates and removes the model for all viewers. Repeated calls have no effect.
     * Use {@link #despawn()} to remove the model temporarily.
     * <pre>{@code
     * tracker.close();
     * }</pre>
     */
    @Override
    public void close() {
        close(TrackerCloseReason.REMOVE);
    }

    /**
     * Closes the tracker, stops updates, and despawns its model.
     *
     * @param reason the reason passed to the close event
     */
    protected void close(TrackerCloseReason reason) {
        if (isClosed.compareAndSet(false, true)) {
            closeEventHandler.accept(this, reason);
            shutdown();
            pipeline.despawn();
            LogUtil.debug(DebugConfig.DebugOption.TRACKER, () -> getClass().getSimpleName() + " closed: " + name());
        }
    }

    /**
     * Despawns the model for all players without closing the tracker completely.
     *
     * @since 1.15.2
     */
    public void despawn() {
        if (!isClosed()) {
            pipeline.despawn();
            LogUtil.debug(DebugConfig.DebugOption.TRACKER, () -> getClass().getSimpleName() + " despawned: " + name());
        }
    }

    /**
     * Returns the tracker modifier.
     *
     * @return the modifier
     * @since 1.15.2
     */
    public TrackerModifier modifier() {
        return modifier;
    }

    /**
     * Pauses or resumes the tracker's ticking.
     *
     * @param pause true to pause, false to resume
     * @return true if the state changed, false otherwise
     * @since 1.15.2
     */
    public boolean pause(boolean pause) {
        return tickPause.compareAndSet(!pause, pause);
    }

    /**
     * Flags the tracker for a forced update on the next tick.
     *
     * @param force true to force update
     * @return true if the state changed
     * @since 1.15.2
     */
    public boolean forceUpdate(boolean force) {
        return readyForForceUpdate.compareAndSet(!force, force);
    }

    /**
     * Spawns the model for a specific player.
     *
     * @param player the target player
     * @param bundler the packet bundler
     * @return true if spawned successfully
     * @since 1.15.2
     */
    protected boolean spawn(PlatformPlayer player, PacketBundler bundler) {
        if (isClosed()) return false;
        if (!EventUtil.call(ModelSpawnAtPlayerEvent.class, () -> new ModelSpawnAtPlayerEvent(player, this)).triggered()) return false;
        return pipeline.spawn(player, bundler, spawned -> {
            LogUtil.debug(DebugConfig.DebugOption.TRACKER, () -> getClass().getSimpleName() + " is spawned at player " + player.name() + ": " + name());
            task(spawned::load);
        });
    }

    /**
     * Removes the model for a specific player.
     *
     * @param player the target player
     * @return true if removed successfully
     * @since 1.15.2
     */
    public boolean remove(PlatformPlayer player) {
        if (isClosed()) return false;
        EventUtil.call(ModelDespawnAtPlayerEvent.class, () -> new ModelDespawnAtPlayerEvent(player, this));
        var result = pipeline.remove(player);
        if (result) LogUtil.debug(DebugConfig.DebugOption.TRACKER, () -> getClass().getSimpleName() + " is despawned at player " + player.name() + ": " + name());
        return result;
    }

    /**
     * Returns the number of players currently viewing the model.
     *
     * @return the player count
     * @since 1.15.2
     */
    public int playerCount() {
        return pipeline.playerCount();
    }

    /**
     * Returns the current location of the model.
     *
     * @return the location
     * @since 1.15.2
     */
    public abstract PlatformLocation location();

    /**
     * Plays an animation by name with default settings.
     *
     * @param animation the animation name
     * @return {@code true} if a bone or script accepted the animation, or {@code false} for an unknown name or no match
     * @since 1.15.2
     */
    public boolean animate(String animation) {
        return animate(animation, AnimationModifier.DEFAULT);
    }

    /**
     * Plays an animation by name with a modifier.
     *
     * @param animation the animation name
     * @param modifier the animation modifier
     * @return {@code true} if a bone or script accepted the animation, or {@code false} for an unknown name or no match
     * @since 1.15.2
     */
    public boolean animate(String animation, AnimationModifier modifier) {
        return animate(animation, modifier, () -> {});
    }

    /**
     * Starts a named animation with a removal callback.
     * The callback belongs to the bone animation and can run when playback is interrupted.
     *
     * @param animation the animation name
     * @param modifier the animation modifier
     * @param removeTask the task to run when the animation ends
     * @return {@code true} if a bone or script accepted the animation, or {@code false} for an unknown name or no match
     * @since 1.15.2
     */
    public boolean animate(String animation, AnimationModifier modifier, Runnable removeTask) {
        return renderer().animation(animation)
            .map(get -> animate(get, modifier, removeTask))
            .orElse(false);
    }

    /**
     * Plays a blueprint animation with a modifier.
     *
     * @param animation the blueprint animation
     * @param modifier the animation modifier
     * @return true if the animation started
     * @since 1.15.2
     */
    public boolean animate(BlueprintAnimation animation, AnimationModifier modifier) {
        return animate(animation, modifier, () -> {});
    }

    /**
     * Attempts to play a registered tracker animation.
     *
     * @param animation the animation and its playback rules
     * @return whether playback started
     */
    public boolean animate(TrackerAnimation<?> animation) {
        return animation.play(this);
    }

    /**
     * Attempts to play a tracker animation with a removal callback.
     *
     * @param animation the animation and its playback rules
     * @param removeTask the callback run when the animation is removed
     * @return whether playback started
     */
    public boolean animate(TrackerAnimation<?> animation, Runnable removeTask) {
        return animation.play(this, removeTask);
    }


    /**
     * Plays a blueprint animation on filtered bones.
     *
     * @param animation the blueprint animation
     * @param modifier the animation modifier
     * @param removeTask the task to run when the animation ends
     * @return true if the animation started
     * @since 1.15.2
     */
    public boolean animate(BlueprintAnimation animation, AnimationModifier modifier, Runnable removeTask) {
        var match = false;
        var script = animation.script(modifier);
        if (script != null) {
            scriptProcessor.addAnimation(animation.name(), script.iterator(modifier), modifier, () -> {});
            match = true;
        }
        match |= pipeline.matchAnimation((b, a) -> b.addAnimation(a, animation, modifier, removeTask));
        if (match && isScheduled()) animationTick();
        return match;
    }

    /**
     * Stops an animation by name.
     *
     * @param animation the animation name
     * @return true if the animation was stopped
     * @since 1.15.2
     */
    public boolean stopAnimation(String animation) {
        return stopAnimation(_ -> true, animation);
    }

    /**
     * Stops an animation on filtered bones.
     *
     * @param filter the bone filter
     * @param animation the animation name
     * @return true if the animation was stopped
     * @since 1.15.2
     */
    public boolean stopAnimation(Predicate<RenderedBone> filter, String animation) {
        return stopAnimation(filter, animation, null);
    }

    /**
     * Stops an animation on filtered bones for a specific player (optional).
     *
     * @param filter the bone filter
     * @param animation the animation name
     * @param player the player (can be null)
     * @return true if the animation was stopped
     * @since 1.15.2
     */
    public boolean stopAnimation(Predicate<RenderedBone> filter, String animation, @Nullable PlatformPlayer player) {
        var match = false;
        match |= scriptProcessor.stopAnimation(animation);
        match |= pipeline.matchTree(b -> b.stopAnimation(filter, animation, player));
        if (match && isScheduled()) animationTick();
        return match;
    }

    /**
     * Replaces a running animation on filtered bones.
     *
     * @param target the name of the animation to replace
     * @param animation the name of the new animation
     * @param modifier the modifier for the new animation
     * @return true if the replacement occurred
     * @since 1.15.2
     */
    public boolean replace(String target, String animation, AnimationModifier modifier) {
        return renderer().animation(animation)
            .map(get -> replace(target, get, modifier))
            .orElse(false);
    }

    /**
     * Replaces a running animation on filtered bones with a blueprint animation.
     *
     * @param target the name of the animation to replace
     * @param animation the new blueprint animation
     * @param modifier the modifier for the new animation
     * @return true if the replacement occurred
     * @since 1.15.2
     */
    public boolean replace(String target, BlueprintAnimation animation, AnimationModifier modifier) {
        var match = false;
        var script = animation.script(modifier);
        if (script != null) {
            scriptProcessor.replaceAnimation(target, script.iterator(modifier), modifier);
            match = true;
        }
        match |= pipeline.matchAnimation((b, a) -> b.replaceAnimation(a, target, animation, modifier));
        if (match && isScheduled()) animationTick();
        return match;
    }

    //--- Listener ---

    /**
     * Registers a hitbox-listener builder hook that is applied when hitboxes are created.
     * <p>
     * This delegates to {@link kr.toxicity.model.api.bone.BoneEventDispatcher#handleCreateHitBox(BiFunction)}
     * in this tracker's render pipeline event dispatcher.
     * </p>
     *
     * <pre>{@code
     * tracker.listenHitBox((bone, builder) -> builder.interact(event -> {
     *     // custom interaction handling
     * }));
     * }</pre>
     *
     * @param function the hitbox listener builder transformer
     * @since 2.1.0
     */
    public void listenHitBox(BiFunction<RenderedBone, HitBoxListener.Builder, HitBoxListener.Builder> function) {
        pipeline.hitboxes().forEach(hb -> {
            var bone = hb.positionSource();
            hb.listener(b -> function.apply(bone, b));
        });
        pipeline.eventDispatcher().handleCreateHitBox(function);
    }

    /**
     * Registers a hitbox event listener for newly created hitboxes.
     * <p>
     * This is a convenience wrapper over {@link #listenHitBox(BiFunction)}.
     * </p>
     *
     * <pre>{@code
     * tracker.listenHitBox(HitBoxInteractEvent.class, event -> {
     *     // custom interaction handling
     * });
     * }</pre>
     *
     * @param eventClass target hitbox event class
     * @param consumer event consumer
     * @param <T> event type
     * @since 2.1.0
     */
    public <T extends HitBoxEvent> void listenHitBox(Class<T> eventClass, Consumer<T> consumer) {
        listenHitBox((_, builder) -> builder.listen(eventClass, consumer));
    }

    /**
     * Creates a hitbox for bones matching a predicate.
     *
     * @param entity the source entity for the hitbox
     * @param listener the hitbox listener
     * @param predicate the bone predicate
     * @return true if any hitboxes were created
     * @since 1.15.2
     */
    public boolean createHitBox(BaseEntity entity, @Nullable HitBoxListener listener, BonePredicate predicate) {
        return tryUpdate((b, p) -> b.createHitBox(entity, p, listener), predicate);
    }

    /**
     * Retrieves or creates a hitbox for a specific bone.
     *
     * @param entity the source entity
     * @param listener the hitbox listener
     * @param predicate the bone predicate
     * @return the hitbox, or null if not found/created
     * @since 1.15.2
     */
    public @Nullable HitBox hitbox(BaseEntity entity, @Nullable HitBoxListener listener, Predicate<RenderedBone> predicate) {
        return pipeline.firstNotNull(bone -> {
            if (predicate.test(bone)) {
                if (bone.getHitBox() == null) bone.createHitBox(entity, BonePredicate.TRUE, listener);
                return bone.getHitBox();
            } else return null;
        });
    }

    /**
     * Creates a nametag for bones matching a predicate.
     *
     * @param predicate the bone predicate
     * @param consumer a consumer to configure the nametag
     * @return true if any nametags were created
     * @since 1.15.2
     */
    public boolean createNametag(BonePredicate predicate, BiConsumer<RenderedBone, ModelNametag> consumer) {
        return tryUpdate((b, p) -> b.createNametag(p, tag -> {
            consumer.accept(b, tag);
            perPlayerTick((tracker, player) -> {
                if (pipeline.getSource() instanceof RenderSource.Entity entity && entity.entity().uuid().equals(player.uuid())) return;
                tag.teleport(tracker.location());
                tag.send(player);
            });
        }), predicate);
    }

    //--- Update action ---

    /**
     * Forces an update action on all bones.
     *
     * @param action the update action
     * @param <T> the action type
     * @since 1.15.2
     */
    public <T extends TrackerUpdateAction> void update(T action) {
        update(action, BonePredicate.TRUE);
    }

    /**
     * Forces an update action on filtered bones.
     *
     * @param action the update action
     * @param predicate the bone predicate
     * @param <T> the action type
     * @since 1.15.2
     */
    public <T extends TrackerUpdateAction> void update(T action, Predicate<RenderedBone> predicate) {
        update(action, BonePredicate.from(predicate));
    }

    /**
     * Forces an update action on filtered bones.
     *
     * @param action the update action
     * @param predicate the bone predicate
     * @param <T> the action type
     * @since 1.15.2
     */
    public <T extends TrackerUpdateAction> void update(T action, BonePredicate predicate) {
        if (tryUpdate(action, predicate)) forceUpdate(true);
    }

    /**
     * Tries to apply an update action to bones matching a predicate.
     *
     * @param action the update action
     * @param predicate the bone predicate
     * @return true if any bones were updated
     * @since 1.15.2
     */
    public boolean tryUpdate(BiPredicate<RenderedBone, BonePredicate> action, BonePredicate predicate) {
        return pipeline.matchTree(predicate, action);
    }

    /**
     * Retrieves a bone by name.
     *
     * @param name the bone name
     * @return the bone, or null if not found
     * @since 1.15.2
     */
    public @Nullable RenderedBone bone(BoneName name) {
        return pipeline.boneOf(name);
    }

    /**
     * Retrieves a bone by name string.
     *
     * @param name the bone name
     * @return the bone, or null if not found
     * @since 1.15.2
     */
    public @Nullable RenderedBone bone(String name) {
        return bone(BonePredicate.name(name));
    }

    /**
     * Retrieves the first bone matching a predicate.
     *
     * @param predicate the bone predicate
     * @return the bone, or null if not found
     * @since 1.15.2
     */
    public @Nullable RenderedBone bone(Predicate<RenderedBone> predicate) {
        return pipeline.stream()
            .filter(predicate)
            .findFirst()
            .orElse(null);
    }

    /**
     * Returns a collection of all bones in the model.
     *
     * @return the bones
     * @since 1.15.2
     */
    public @Unmodifiable Collection<RenderedBone> bones() {
        return pipeline.bones();
    }

    /**
     * Returns a stream of all model displays.
     *
     * @return the displays
     * @since 1.15.2
     */
    public Stream<ModelDisplay> displays() {
        return pipeline.stream()
            .map(RenderedBone::getDisplay)
            .filter(Objects::nonNull);
    }

    /**
     * Hides the tracker from a specific player.
     *
     * @param player the target player
     * @return true if hidden successfully
     * @since 1.15.2
     */
    public boolean hide(PlatformPlayer player) {
        return EventUtil.call(PlayerHideTrackerEvent.class, () -> new PlayerHideTrackerEvent(this, player)).triggered() && pipeline.hide(player);
    }

    /**
     * Checks if the tracker is hidden from a specific player.
     *
     * @param player the target player
     * @return true if hidden
     * @since 1.15.2
     */
    public boolean isHide(PlatformPlayer player) {
        return pipeline.isHide(player);
    }

    /**
     * Shows the tracker to a specific player.
     *
     * @param player the target player
     * @return true if shown successfully
     * @since 1.15.2
     */
    public boolean show(PlatformPlayer player) {
        return EventUtil.call(PlayerShowTrackerEvent.class, () -> new PlayerShowTrackerEvent(this, player)).triggered() && pipeline.show(player);
    }

    /**
     * Registers a handler for the tracker close event.
     *
     * @param consumer the handler
     * @since 1.15.2
     */
    public void handleCloseEvent(BiConsumer<Tracker, TrackerCloseReason> consumer) {
        closeEventHandler = closeEventHandler.andThen(Objects.requireNonNull(consumer));
    }

    /**
     * Checks if the model is spawned for a player (by UUID).
     *
     * @param uuid the player UUID
     * @return true if spawned
     * @since 1.15.2
     */
    public boolean isSpawned(UUID uuid) {
        return pipeline.isSpawned(uuid);
    }

    /**
     * Checks if the model is spawned for a player.
     *
     * @param player the player
     * @return true if spawned
     * @since 1.15.2
     */
    public boolean isSpawned(PlatformPlayer player) {
        return isSpawned(player.uuid());
    }

    /**
     * Returns the renderer associated with this tracker.
     *
     * @return the renderer
     * @since 1.15.2
     */
    public ModelRenderer renderer() {
        return pipeline.getParent();
    }

    /**
     * Marks the tracker for removal.
     *
     * @param removal true to mark for removal
     * @since 1.15.2
     */
    @ApiStatus.Internal
    public void forRemoval(boolean removal) {
        forRemoval.set(removal);
    }

    /**
     * Checks if the tracker is marked for removal.
     *
     * @return true if marked for removal
     * @since 1.15.2
     */
    @ApiStatus.Internal
    public boolean forRemoval() {
        return forRemoval.get();
    }

    /**
     * Returns the runtime context used by this tracker's animations.
     * Entity trackers in the same registry share a context. Each dummy tracker has its own context.
     *
     * <pre>{@code
     * var context = tracker.keyframeContext();
     * context.set("custom_weight", 0.5F);
     * }</pre>
     *
     * @return the live context used to evaluate runtime keyframes
     * @since 3.7.0
     */
    public final KeyframeRuntimeContext keyframeContext() {
        return keyframeContext;
    }

    @Override
    public boolean equals(@Nullable Object o) {
        if (o == this) return true;
        if (!(o instanceof Tracker tracker)) return false;
        return name().equals(tracker.name());
    }

    @Override
    public int hashCode() {
        return name().hashCode();
    }

    @Override
    public String toString() {
        return name();
    }
}
