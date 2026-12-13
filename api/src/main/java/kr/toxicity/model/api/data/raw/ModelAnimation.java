/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.raw;

import com.google.gson.JsonPrimitive;
import com.google.gson.annotations.SerializedName;
import it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationIterator;
import kr.toxicity.model.api.animation.AnimationProgress;
import kr.toxicity.model.api.animation.keyframe.KeyframeDatapoint;
import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.data.blueprint.AnimationGenerator;
import kr.toxicity.model.api.data.blueprint.BlueprintAnimation;
import kr.toxicity.model.api.data.blueprint.BlueprintAnimator;
import kr.toxicity.model.api.data.blueprint.BlueprintElement;
import kr.toxicity.model.api.manager.ScriptManager;
import kr.toxicity.model.api.script.AnimationScript;
import kr.toxicity.model.api.script.BlueprintScript;
import kr.toxicity.model.api.script.TimeScript;
import kr.toxicity.model.api.util.InterpolationUtil;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static kr.toxicity.model.api.util.CollectionUtil.associate;

/**
 * Represents a raw animation definition from a model file.
 * <p>
 * This record holds the properties of an animation, such as its name, length, loop mode,
 * and the animators that define the keyframes for each bone group.
 * </p>
 *
 * @param name the name of the animation
 * @param loop the loop mode (e.g., play_once, loop, hold)
 * @param override whether this animation should override others
 * @param uuid the unique identifier of the animation
 * @param second the total length of the animation in seconds
 * @param blendWeight the optional numeric or Molang blend weight; null defaults to one
 * @param animators a map of animators, keyed by the UUID of the bone group they affect
 * @since 1.15.2
 */
@ApiStatus.Internal
public record ModelAnimation(
    @NotNull String name,
    @Nullable AnimationIterator.Type loop,
    boolean override,
    @NotNull String uuid,
    @SerializedName("length") float second,
    @Nullable @SerializedName("blend_weight") JsonPrimitive blendWeight,
    @Nullable Map<String, ModelAnimator> animators
) {

    /**
     * Supplies model loading state and blend weight while converting animation keyframes.
     * <pre>{@code
     * var context = new ModelAnimation.AnimationContext(model, KeyframeDatapoint.ONE);
     * }</pre>
     *
     * @param model the model loading context
     * @param blendWeight the animation blend weight
     * @since 3.7.0
     */
    public record AnimationContext(
        @NotNull ModelLoadContext model,
        @NotNull KeyframeDatapoint blendWeight
    ) {}

    /**
     * Converts this raw animation data into a processed {@link BlueprintAnimation}.
     * The transform timeline uses the tick-rounded duration, and effect keyframes are scheduled on the same tick grid.
     * A null or blank blend weight defaults to one. Other values are applied to transform keyframes.
     * <pre>{@code
     * var blueprint = animation.toBlueprint(loadContext, roots);
     * }</pre>
     *
     * @param context the model loading context
     * @param elements the list of root blueprint elements
     * @return the blueprint animation
     * @since 1.15.2
     */
    public @NotNull BlueprintAnimation toBlueprint(
        @NotNull ModelLoadContext context,
        @NotNull List<BlueprintElement> elements
    ) {
        var ctx = new AnimationContext(context, KeyframeDatapoint.fromJson(blendWeight(), KeyframeDatapoint.ONE, context.placeholder));
        var lengthTicks = InterpolationUtil.secondsToTicks(second);
        var animators = AnimationGenerator.generateTicks(lengthTicks, elements, associate(
            animators().entrySet().stream()
                .filter(e -> ctx.model.availableUUIDs.contains(e.getKey()))
                .map(Map.Entry::getValue)
                .filter(ModelAnimator::isAvailable)
                .map(a -> buildAnimationData(ctx, a)),
            BlueprintAnimator.AnimatorData::name
        ));
        return new BlueprintAnimation(
            name(),
            loop(),
            InterpolationUtil.ticksToSeconds(lengthTicks),
            override(),
            animators,
            Optional.ofNullable(animators().get("effects"))
                .filter(ModelAnimator::isNotEmpty)
                .map(a -> toScript(a, context.placeholder, lengthTicks))
                .orElseGet(() -> BlueprintScript.fromEmpty(this)),
            animators.isEmpty() ? AnimationProgress.emptyStorageTicks(lengthTicks) : animators.values()
                .iterator()
                .next()
                .keyframe()
                .toEmpty()
        );
    }

    /**
     * Builds an effect timeline from tick-rounded times and stores successive delays in ticks.
     *
     * @param animator the raw effect track
     * @param placeholder the model placeholder used to resolve script variables
     * @param lengthTicks the animation end tick
     * @return the effect script with its original duration metadata
     */
    private @NotNull BlueprintScript toScript(
        @NotNull ModelAnimator animator,
        @NotNull ModelPlaceholder placeholder,
        int lengthTicks
    ) {
        var scripts = new Int2ObjectAVLTreeMap<List<AnimationScript>>();
        scripts.put(0, new ArrayList<>());
        scripts.put(lengthTicks, new ArrayList<>());
        animator.stream()
            .filter(f -> f.point().hasScript())
            .forEach(frame -> {
                var tick = frame.tick();
                Arrays.stream(frame.point().script().split("\n"))
                    .map(placeholder)
                    .map(BetterModel.platform().manager(ScriptManager.class)::build)
                    .filter(Objects::nonNull)
                    .forEach(script -> scripts.computeIfAbsent(tick, _ -> new ArrayList<>()).add(script));
            });
        var array = new TimeScript[scripts.size()];
        var previousTick = 0;
        var i = 0;
        for (var entry : scripts.int2ObjectEntrySet()) {
            var tick = entry.getIntKey();
            array[i++] = TimeScript.afterTicks(tick - previousTick, AnimationScript.of(entry.getValue()));
            previousTick = tick;
        }
        return new BlueprintScript(
            name(),
            loop(),
            second(),
            List.of(array)
        );
    }

    /**
     * Returns the loop mode of the animation.
     *
     * @return the loop mode, defaulting to {@link AnimationIterator.Type#PLAY_ONCE} if null
     * @since 1.15.2
     */
    @Override
    public @NotNull AnimationIterator.Type loop() {
        return loop != null ? loop : AnimationIterator.Type.PLAY_ONCE;
    }

    /**
     * Returns the map of animators for this animation.
     *
     * @return the animators, or an empty map if null
     * @since 1.15.2
     */
    @Override
    @NotNull
    public Map<String, ModelAnimator> animators() {
        return animators != null ? animators : Collections.emptyMap();
    }

    @NotNull
    private BlueprintAnimator.AnimatorData buildAnimationData(@NotNull AnimationContext context, @NotNull ModelAnimator animator) {
        var position = new ArrayList<KeyframePoint>();
        var rotation = new ArrayList<KeyframePoint>();
        var scale = new ArrayList<KeyframePoint>();
        var version = context.model.meta.formatVersion();
        animator.stream().filter(keyframe -> keyframe.second() <= second()).forEach(keyframe -> {
            switch (keyframe.channel()) {
                case POSITION -> position.add(keyframe.point(context, version.positionAxis()));
                case ROTATION -> rotation.add(keyframe.point(context, version.rotationAxis()));
                case SCALE -> scale.add(keyframe.point(context, version.scaleAxis(), v -> v));
            }
        });
        return new BlueprintAnimator.AnimatorData(
            animator.name(),
            position,
            scale,
            rotation,
            animator.rotationGlobal()
        );
    }
}
