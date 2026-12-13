/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import it.unimi.dsi.fastutil.floats.FloatSortedSet;
import kr.toxicity.model.api.animation.keyframe.KeyframeOperator;
import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.animation.keyframe.KeyframeTimeline;
import kr.toxicity.model.api.bone.BoneMovement;
import kr.toxicity.model.api.util.MathUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static kr.toxicity.model.api.util.InterpolationUtil.*;

/**
 * Stores the ordered animation progresses for a keyframe timeline.
 *
 * <pre>{@code
 * AnimationKeyframe keyframe = new AnimationKeyframe(new AnimationProgress[0]);
 * int count = keyframe.size();
 * }</pre>
 *
 * @param progresses the ordered animation progresses
 * @since 3.7.0
 */
public record AnimationKeyframe(
    @NotNull AnimationProgress[] progresses
) implements TimedStorage<AnimationProgress> {

    /**
     * Builds a timeline by sampling the transform channels at the supplied points.
     * Each frame stores the time elapsed since the previous sample, starting at zero seconds.
     * A discontinuity reported by any channel marks the frame to skip display interpolation.
     * <pre>{@code
     * var timeline = AnimationKeyframe.buildSeconds(position, rotation, scale, rotationGlobal, sampleSeconds);
     * }</pre>
     *
     * @param position position keyframe points
     * @param rotation rotation keyframe points
     * @param scale scale keyframe points
     * @param rotationGlobal whether rotation is global
     * @param sampleSeconds sorted sample times in seconds
     * @return the sampled animation keyframe
     * @since 3.9.0
     */
    @NotNull
    public static AnimationKeyframe buildSeconds(
        @NotNull List<KeyframePoint> position,
        @NotNull List<KeyframePoint> rotation,
        @NotNull List<KeyframePoint> scale,
        boolean rotationGlobal,
        @NotNull FloatSortedSet sampleSeconds
    ) {
        var builder = new Builder(sampleSeconds.size(), position, rotation, scale);
        var delaySeconds = new float[sampleSeconds.size()];
        var previousSecond = 0F;
        var iterator = sampleSeconds.iterator();
        for (int i = 0; i < delaySeconds.length; i++) {
            var second = iterator.nextFloat();
            delaySeconds[i] = second - previousSecond;
            builder.write(second, secondsToTicks(delaySeconds[i]));
            previousSecond = second;
        }
        return builder.build(rotationGlobal, delaySeconds);
    }

    /**
     * Samples the transform channels at absolute Minecraft ticks and stores relative delays in ticks.
     * <pre>{@code
     * var timeline = AnimationKeyframe.buildTicks(position, rotation, scale, false, new int[]{0, 5, 10});
     * }</pre>
     *
     * @param position position keyframe points
     * @param rotation rotation keyframe points
     * @param scale scale keyframe points
     * @param rotationGlobal whether rotation is global
     * @param ticks ordered absolute sample ticks
     * @return the sampled animation keyframe
     * @since 3.9.0
     */
    public static @NotNull AnimationKeyframe buildTicks(
        @NotNull List<KeyframePoint> position,
        @NotNull List<KeyframePoint> rotation,
        @NotNull List<KeyframePoint> scale,
        boolean rotationGlobal,
        int @NotNull [] ticks
    ) {
        var builder = new Builder(ticks.length, position, rotation, scale);
        var previousTick = 0;
        for (int tick : ticks) {
            builder.write(ticksToSeconds(tick), tick - previousTick);
            previousTick = tick;
        }
        return builder.build(rotationGlobal, null);
    }

    private static final class Builder {
        final boolean[] skipInterpolation;
        final int[] delayTicks;
        final VectorPointBuilder positionSampler;
        final VectorPointBuilder rotationSampler;
        final VectorPointBuilder scaleSampler;
        final KeyframeTimeline.Builder position;
        final KeyframeTimeline.Builder rotation;
        final KeyframeTimeline.Builder scale;

        int index;

        Builder(
            int size,
            @NotNull List<KeyframePoint> positions,
            @NotNull List<KeyframePoint> rotations,
            @NotNull List<KeyframePoint> scales
        ) {
            delayTicks = new int[size];
            skipInterpolation = new boolean[size];
            positionSampler = interpolatorFor(positions);
            rotationSampler = interpolatorFor(rotations);
            scaleSampler = interpolatorFor(scales);
            position = channel(size, positions);
            rotation = channel(size, rotations);
            scale = channel(size, scales);
        }

        private static @NotNull KeyframeTimeline.Builder channel(int size, @NotNull List<KeyframePoint> points) {
            return points.stream().allMatch(KeyframePoint::isConstant)
                ? KeyframeTimeline.constantBuilder(size)
                : KeyframeTimeline.runtimeBuilder(size);
        }

        void write(float second, int intervalTicks) {
            var pos = positionSampler.build(second);
            var rot = rotationSampler.build(second);
            var scl = scaleSampler.build(second);
            position.append(pos.vector());
            rotation.append(rot.vector());
            scale.append(scl.vector());
            delayTicks[index] = intervalTicks;
            skipInterpolation[index] = pos.skipInterpolation() || rot.skipInterpolation() || scl.skipInterpolation();
            index++;
        }

        @NotNull AnimationKeyframe build(boolean rotateGlobal, float @Nullable [] delaySeconds) {
            var data = new ProgressData(
                position.build(),
                rotation.build(),
                scale.build(),
                delayTicks,
                delaySeconds,
                skipInterpolation,
                rotateGlobal
            );
            return new AnimationKeyframe(IntStream.range(0, delayTicks.length)
                .mapToObj(i -> data.isZero(i) ? data.empty(i) : new ArrayProgress(data, i))
                .toArray(AnimationProgress[]::new));
        }
    }

    private record ProgressData(
        @NotNull KeyframeTimeline position,
        @NotNull KeyframeTimeline rotation,
        @NotNull KeyframeTimeline scale,
        int @NotNull [] delayTicks,
        float @Nullable [] delaySeconds,
        boolean[] skipInterpolation,
        boolean rotateGlobal
    ) {
        @NotNull AnimationProgress empty(int index) {
            return delaySeconds == null
                ? AnimationProgress.emptyTicks(delayTicks[index], skipInterpolation[index], rotateGlobal)
                : AnimationProgress.emptySeconds(delaySeconds[index], skipInterpolation[index], rotateGlobal);
        }

        boolean isZero(int index) {
            return position.isZero(index) && rotation.isZero(index) && scale.isZero(index);
        }
    }

    private record ArrayProgress(@NotNull ProgressData data, int index) implements AnimationProgress {

        @Override
        public @NotNull BoneMovement animate(@NotNull KeyframeRuntimeContext context, @NotNull BoneMovement movement, @NotNull BoneMovement dest) {

            var destPos = movement.position().get(dest.position());
            var destScl = movement.scale().get(dest.scale());
            var destRot = movement.rotation().get(dest.rotation());
            var destRawRot = movement.rawRotation().get(dest.rawRotation());

            data.position.apply(index, context, destPos, KeyframeOperator.ADD);
            data.scale.apply(index, context, destScl, KeyframeOperator.SCALE_MUL);
            MathUtil.toQuaternion(data.rotation.apply(index, context, destRawRot, KeyframeOperator.ADD), destRot);

            return dest;
        }

        @Override
        public @NotNull AnimationProgress toEmpty() {
            if (data.delaySeconds != null) return AnimationProgress.super.toEmpty();
            return tick() <= 0 ? EMPTY : data.empty(index);
        }

        @Override
        public float second() {
            return data.delaySeconds == null ? ticksToSeconds(tick()) : data.delaySeconds[index];
        }

        @Override
        public int tick() {
            return data.delayTicks[index];
        }

        @Override
        public boolean skipInterpolation() {
            return data.skipInterpolation[index];
        }

        @Override
        public boolean globalRotation() {
            return data.rotateGlobal;
        }
    }

    /**
     * Returns the progress at the specified index.
     *
     * @param i the progress index
     * @return the progress at the index
     * @throws IndexOutOfBoundsException if the index is outside the timeline
     */
    @Override
    public @NotNull AnimationProgress get(int i) {
        return progresses[i];
    }

    /**
     * Returns the last progress.
     *
     * @return the last progress
     * @throws IndexOutOfBoundsException if the timeline is empty
     */
    @Override
    public @NotNull AnimationProgress getLast() {
        return get(progresses.length - 1);
    }

    /**
     * Returns the number of progresses.
     *
     * @return the number of progresses
     */
    @Override
    public int size() {
        return progresses.length;
    }

    /**
     * Returns a timeline containing an empty equivalent of each progress.
     *
     * @return the empty progress timeline
     * @since 3.7.0
     */
    public @NotNull TimedStorage<AnimationProgress> toEmpty() {
        return TimedStorage.listOf(Arrays.stream(progresses)
            .map(AnimationProgress::toEmpty)
            .toList());
    }
}
