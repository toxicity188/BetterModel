/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import kr.toxicity.model.api.animation.keyframe.KeyframeOperator;
import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.animation.keyframe.KeyframeTimeline;
import kr.toxicity.model.api.bone.BoneMovement;
import kr.toxicity.model.api.util.MathUtil;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static kr.toxicity.model.api.util.InterpolationUtil.interpolatorFor;
import static kr.toxicity.model.api.util.InterpolationUtil.ticksToSeconds;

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
    AnimationProgress[] progresses
) implements TimedStorage<AnimationProgress> {

    /**
     * Samples the transform channels at absolute Minecraft ticks and stores relative delays in ticks.
     * A discontinuity reported by any channel marks the frame to skip display interpolation.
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
    @ApiStatus.Internal
    public static AnimationKeyframe buildTicks(
        List<KeyframePoint> position,
        List<KeyframePoint> rotation,
        List<KeyframePoint> scale,
        boolean rotationGlobal,
        int[] ticks
    ) {
        var size = ticks.length;
        var delayTicks = new int[size];
        var skipInterpolation = new boolean[size];
        var positionSampler = interpolatorFor(position);
        var rotationSampler = interpolatorFor(rotation);
        var scaleSampler = interpolatorFor(scale);
        var positions = channel(size, position);
        var rotations = channel(size, rotation);
        var scales = channel(size, scale);

        var previousTick = 0;
        for (int i = 0; i < size; i++) {
            var tick = ticks[i];
            var second = ticksToSeconds(tick);
            var pos = positionSampler.build(second);
            var rot = rotationSampler.build(second);
            var scl = scaleSampler.build(second);
            positions.append(pos.vector());
            rotations.append(rot.vector());
            scales.append(scl.vector());
            delayTicks[i] = tick - previousTick;
            skipInterpolation[i] = pos.skipInterpolation() || rot.skipInterpolation() || scl.skipInterpolation();
            previousTick = tick;
        }

        var data = new ProgressData(
            positions.build(),
            rotations.build(),
            scales.build(),
            delayTicks,
            skipInterpolation,
            rotationGlobal
        );
        return new AnimationKeyframe(IntStream.range(0, size)
            .mapToObj(i -> data.isZero(i) ? data.empty(i) : new ArrayProgress(data, i))
            .toArray(AnimationProgress[]::new));
    }

    private static KeyframeTimeline.Builder channel(int size, List<KeyframePoint> points) {
        return points.stream().allMatch(KeyframePoint::isConstant)
            ? KeyframeTimeline.constantBuilder(size)
            : KeyframeTimeline.runtimeBuilder(size);
    }

    private record ProgressData(
        KeyframeTimeline position,
        KeyframeTimeline rotation,
        KeyframeTimeline scale,
        int[] delayTicks,
        boolean[] skipInterpolation,
        boolean rotateGlobal
    ) {
        AnimationProgress empty(int index) {
            return AnimationProgress.emptyTicks(delayTicks[index], skipInterpolation[index], rotateGlobal);
        }

        boolean isZero(int index) {
            return position.isZero(index) && rotation.isZero(index) && scale.isZero(index);
        }
    }

    private record ArrayProgress(ProgressData data, int index) implements AnimationProgress {

        @Override
        @Contract("_, _, _ -> param3")
        public BoneMovement animate(KeyframeRuntimeContext context, BoneMovement movement, BoneMovement dest) {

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
        public AnimationProgress toEmpty() {
            return tick() <= 0 ? EMPTY : data.empty(index);
        }

        @Override
        public float second() {
            return ticksToSeconds(tick());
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
    public AnimationProgress get(int i) {
        return progresses[i];
    }

    /**
     * Returns the last progress.
     *
     * @return the last progress
     * @throws IndexOutOfBoundsException if the timeline is empty
     */
    @Override
    public AnimationProgress getLast() {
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
    public TimedStorage<AnimationProgress> toEmpty() {
        return TimedStorage.listOf(Arrays.stream(progresses)
            .map(AnimationProgress::toEmpty)
            .toList());
    }
}
