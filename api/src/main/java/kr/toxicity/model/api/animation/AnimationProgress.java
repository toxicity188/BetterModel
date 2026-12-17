/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.bone.BoneMovement;
import kr.toxicity.model.api.util.InterpolationUtil;
import lombok.Value;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Contract;

import java.util.List;

/**
 * Represents the state of an animation at a specific keyframe.
 * <p>
 * This interface defines how to apply the keyframe's transformation to a bone's movement.
 * </p>
 *
 * @since 2.0.0
 */
public interface AnimationProgress extends Timed {
    /**
     * An empty animation progress that applies no transformation.
     * @since 2.0.0
     */
    AnimationProgress EMPTY = emptyTicks(0);

    /**
     * Checks if interpolation should be skipped after this keyframe.
     *
     * @return true to skip interpolation, false otherwise
     * @since 2.0.0
     */
    boolean skipInterpolation();

    /**
     * Checks if the rotation in this keyframe should be applied globally.
     *
     * @return true for global rotation, false for local
     * @since 2.0.0
     */
    boolean globalRotation();

    /**
     * Creates an empty frame with a delay in seconds.
     * <pre>{@code
     * var frame = AnimationProgress.emptySeconds(0.08F);
     * }</pre>
     *
     * @param seconds the delay in seconds
     * @return the empty frame
     * @since 3.9.0
     */
    @Contract(value = "_ -> new", pure = true)
    static AnimationProgress emptySeconds(float seconds) {
        return emptySeconds(seconds, false, false);
    }

    /**
     * Preserves the supplied seconds and rounds the playback delay to the nearest tick.
     * <pre>{@code
     * var frame = AnimationProgress.emptySeconds(0.08F, true, false);
     * }</pre>
     *
     * @param seconds the delay in seconds
     * @param skipInterpolation whether to skip display interpolation
     * @param globalRotation whether rotation is global
     * @return the empty frame
     * @since 3.9.0
     */
    @Contract(value = "_, _, _ -> new", pure = true)
    static AnimationProgress emptySeconds(float seconds, boolean skipInterpolation, boolean globalRotation) {
        return new EmptyProgress(seconds, InterpolationUtil.secondsToTicks(seconds), skipInterpolation, globalRotation);
    }

    /**
     * Creates an empty frame with a delay in ticks.
     * <pre>{@code
     * var frame = AnimationProgress.emptyTicks(2);
     * }</pre>
     *
     * @param ticks the delay in ticks
     * @return the empty frame
     * @since 3.9.0
     */
    @Contract(value = "_ -> new", pure = true)
    static AnimationProgress emptyTicks(int ticks) {
        return emptyTicks(ticks, false, false);
    }

    /**
     * Creates an empty frame with the exact playback delay in Minecraft ticks.
     * <pre>{@code
     * var frame = AnimationProgress.emptyTicks(2, true, false);
     * }</pre>
     *
     * @param ticks the delay in ticks
     * @param skipInterpolation whether to skip display interpolation
     * @param globalRotation whether rotation is global
     * @return the empty frame
     * @since 3.9.0
     */
    @Contract(value = "_, _, _ -> new", pure = true)
    static AnimationProgress emptyTicks(int ticks, boolean skipInterpolation, boolean globalRotation) {
        return new EmptyProgress(InterpolationUtil.ticksToSeconds(ticks), ticks, skipInterpolation, globalRotation);
    }

    /**
     * Converts this progress to empty progress at the same time.
     *
     * @return an empty progress
     * @since 2.0.0
     */
    default AnimationProgress toEmpty() {
        var second = second();
        return second <= 0 ? EMPTY : emptySeconds(second, skipInterpolation(), globalRotation());
    }

    /**
     * Creates an empty timeline with a duration in seconds.
     * <pre>{@code
     * var timeline = AnimationProgress.emptyStorageSeconds(1F);
     * }</pre>
     *
     * @param seconds the duration in seconds
     * @return the start and end frames
     * @since 3.9.0
     */
    static TimedStorage<AnimationProgress> emptyStorageSeconds(float seconds) {
        return TimedStorage.listOf(List.of(EMPTY, emptySeconds(seconds)));
    }

    /**
     * Creates an empty timeline ending at the specified Minecraft tick.
     * <pre>{@code
     * var timeline = AnimationProgress.emptyStorageTicks(20);
     * }</pre>
     *
     * @param ticks the duration in ticks
     * @return the start and end frames
     * @since 3.9.0
     */
    static TimedStorage<AnimationProgress> emptyStorageTicks(int ticks) {
        return TimedStorage.listOf(List.of(EMPTY, emptyTicks(ticks)));
    }

    /**
     * Evaluates this keyframe using the supplied base movement.
     *
     * @param context the runtime context for evaluating keyframe expressions
     * @param movement the base movement
     * @param dest mutable storage for the result
     * @return the destination containing the evaluated movement
     */
    BoneMovement animate(KeyframeRuntimeContext context, BoneMovement movement, BoneMovement dest);

    /**
     * Copies the base movement without applying a transform.
     */
    @Value
    @Accessors(fluent = true)
    class EmptyProgress implements AnimationProgress {
        float second;
        int tick;
        boolean skipInterpolation;
        boolean globalRotation;

        private EmptyProgress(float second, int tick, boolean skipInterpolation, boolean globalRotation) {
            this.second = second;
            this.tick = tick;
            this.skipInterpolation = skipInterpolation;
            this.globalRotation = globalRotation;
        }

        @Override
        @Contract("_, _, _ -> param3")
        public BoneMovement animate(KeyframeRuntimeContext context, BoneMovement movement, BoneMovement dest) {
            return dest.set(movement);
        }

        @Override
        public AnimationProgress toEmpty() {
            return this;
        }
    }
}
