/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import it.unimi.dsi.fastutil.floats.*;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.AnimationKeyframe;
import kr.toxicity.model.api.animation.keyframe.KeyframeOperator;
import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.bone.BoneName;
import kr.toxicity.model.api.util.InterpolationUtil.VectorPointBuilder;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

import static kr.toxicity.model.api.util.CollectionUtil.*;
import static kr.toxicity.model.api.util.InterpolationUtil.interpolatorFor;
import static kr.toxicity.model.api.util.MathUtil.*;

/**
 * Generates animation data by interpolating keyframes and calculating bone movements.
 * <p>
 * This class processes raw animation points and generates smooth transitions for position, rotation, and scale.
 * It handles the creation of intermediate frames to ensure fluid motion, especially for rotations.
 * </p>
 *
 * @since 1.15.2
 */
@ApiStatus.Internal
public final class AnimationGenerator {

    private static final float MIN_ROTATION_DOT = (float) Math.cos(Math.toRadians(179.9 / 2));
    private static final double REVERSAL_TOLERANCE = Math.toRadians(2.0 / 2);

    private final @NotNull List<Bone> bones = new ArrayList<>();

    /**
     * Creates a map of blueprint animators from the provided animation data.
     * The bones share a timeline built from tick-rounded keyframe times and the supplied endpoints.
     * Configured interpolation frames are added first, followed by rotation splits and step frames.
     * <pre>{@code
     * var animators = AnimationGenerator.generate(animation.tickTime(), roots, pointsByBone);
     * }</pre>
     *
     * @param length the animation end time in seconds, normally aligned to a Minecraft tick
     * @param children the list of root blueprint elements (bones)
     * @param pointMap a map containing raw animation data for each bone
     * @return a map of generated blueprint animators keyed by bone name
     * @since 1.15.2
     */
    public static @NotNull Map<BoneName, BlueprintAnimator> generate(
        float length,
        @NotNull List<BlueprintElement> children,
        @NotNull Map<BoneName, BlueprintAnimator.AnimatorData> pointMap
    ) {
        var floatSet = mapFloat(pointMap.values()
            .stream()
            .flatMap(BlueprintAnimator.AnimatorData::allPoints), KeyframePoint::tickTime, () -> new FloatAVLTreeSet(FRAME_COMPARATOR));
        floatSet.add(0F);
        floatSet.add(length);
        var generator = new AnimationGenerator(children, pointMap);
        insertLerpFrame(floatSet);
        generator.interpolateRotation(floatSet);
        generator.interpolateStep(floatSet);
        return associate(
            pointMap.values(),
            BlueprintAnimator.AnimatorData::name,
            data -> new BlueprintAnimator(
                data.name(),
                AnimationKeyframe.build(data.position(), data.rotation(), data.scale(), data.rotationGlobal(), floatSet)
            )
        );
    }

    AnimationGenerator(
        @NotNull List<BlueprintElement> children,
        @NotNull Map<BoneName, BlueprintAnimator.AnimatorData> pointMap
    ) {
        addBones(children, -1, pointMap);
    }

    private void addBones(
        @NotNull List<BlueprintElement> children,
        int parent,
        @NotNull Map<BoneName, BlueprintAnimator.AnimatorData> pointMap
    ) {
        for (var element : children) {
            if (!(element instanceof BlueprintElement.Group group)) continue;
            var data = pointMap.get(group.name());
            var rotation = data == null || data.rotation().isEmpty()
                ? null
                : interpolatorFor(data.rotation());
            var bind = group.rotation().toVector();
            var inherited = data != null && data.rotationGlobal() ? -1 : parent;
            var index = bones.size();
            bones.add(new Bone(inherited, data, bind, toQuaternion(bind), rotation));
            addBones(group.children(), index, pointMap);
        }
    }

    private record Bone(
        int parent,
        @Nullable BlueprintAnimator.AnimatorData data,
        @NotNull Vector3f bind,
        @NotNull Quaternionf bindRotation,
        @Nullable VectorPointBuilder rotation
    ) {}

    /**
     * Inserts shared keyframes where display interpolation would lose the sampled rotation path.
     * Samples intervening Minecraft ticks only for unsafe endpoint rotations or complete local Euler turns.
     * Prefers splits that preserve the path and uses fewer frames when split costs are equal.
     * <pre>{@code
     * generator.interpolateRotation(frameTimes);
     * }</pre>
     *
     * @param floats the set of keyframe times to update
     * @since 1.15.2
     */
    public void interpolateRotation(@NotNull FloatSortedSet floats) {
        if (floats.size() < 2 || bones.stream().noneMatch(bone -> bone.rotation != null)) return;
        var times = floats.toFloatArray();
        var start = new RotationFrame();
        var end = new RotationFrame();
        for (int i = 1; i < times.length; i++) {
            var from = times[i - 1];
            var to = times[i];
            if (to - from < MINECRAFT_TICK_SECONDS * 2 - FLOAT_COMPARISON_EPSILON) continue;

            // Only adjacent intervals can share a sample. Finish each split before reusing its buffers.
            if (start.time != from) start.sample(from);
            end.sample(to);
            var safe = canInterpolateRotation(List.of(start, end), 0, 1);
            if (!safe || start.hasFullTurnTo(end)) {
                splitRotation(floats, start, end, safe);
            }
            var previous = start;
            start = end;
            end = previous;
        }
    }

    private void splitRotation(
        @NotNull FloatSortedSet floats,
        @NotNull RotationFrame start,
        @NotNull RotationFrame end,
        boolean safeEndpoints
    ) {
        var samples = new ArrayList<RotationFrame>();
        samples.add(start);
        for (long tick = (long) Math.floor((double) start.time * MINECRAFT_TICKS_PER_SECOND) + 1; ; tick++) {
            var time = tick * MINECRAFT_TICK_SECONDS;
            if (!frameSpacing(time, end.time)) break;
            if (frameSpacing(start.time, time) && time > samples.getLast().time) {
                var frame = new RotationFrame();
                frame.sample(time);
                samples.add(frame);
            }
        }
        if (samples.size() == 1) return;
        samples.add(end);
        // A rejected endpoint pair also fails the full path check, regardless of the interior samples.
        if (safeEndpoints && canInterpolateRotation(samples, 0, samples.size() - 1)) return;
        rotationSplits(floats, samples);
    }

    private final class RotationFrame {
        private float time = Float.NaN;
        private final @NotNull Vector3f[] localEuler = new Vector3f[bones.size()];
        private final @NotNull Quaternionf[] world = new Quaternionf[bones.size()];

        RotationFrame() {
            for (int i = 0; i < bones.size(); i++) {
                var bone = bones.get(i);
                localEuler[i] = bone.rotation == null ? bone.bind : new Vector3f();
                world[i] = new Quaternionf(bone.bindRotation);
            }
        }

        void sample(float time) {
            this.time = time;
            for (int i = 0; i < bones.size(); i++) {
                var bone = bones.get(i);
                var value = world[i];
                if (bone.rotation != null) {
                    var local = bone.rotation.build(time).vector()
                        .eval(KeyframeRuntimeContext.empty(), localEuler[i], KeyframeOperator.SET)
                        .add(bone.bind);
                    toQuaternion(local, value);
                    if (bone.parent >= 0) world[bone.parent].mul(value, value);
                } else if (bone.parent >= 0) {
                    world[bone.parent].mul(bone.bindRotation, value);
                }
            }
        }

        boolean hasFullTurnTo(@NotNull RotationFrame end) {
            for (int i = 0; i < localEuler.length; i++) {
                var a = localEuler[i];
                var b = end.localEuler[i];
                if (a == b) continue;
                if (Math.abs(b.x - a.x) >= 360F || Math.abs(b.y - a.y) >= 360F || Math.abs(b.z - a.z) >= 360F) return true;
            }
            return false;
        }
    }

    private static boolean frameSpacing(float start, float end) {
        return end - start + FLOAT_COMPARISON_EPSILON >= MINECRAFT_TICK_SECONDS;
    }

    private static boolean canInterpolateRotation(@NotNull List<RotationFrame> samples, int from, int to) {
        var start = samples.get(from);
        var end = samples.get(to);
        for (int i = 0; i < start.world.length; i++) {
            var a = start.world[i];
            var b = end.world[i];
            var dot = quaternionDot(a, b);
            // Keep the sign of the continuous lift. Minecraft SLERP flips a negative endpoint dot.
            if (!(dot > MIN_ROTATION_DOT)) return false;
            var minFromStart = 1F;
            var maxToEnd = Math.min(1F, dot);
            for (int j = from + 1; j <= to; j++) {
                var q = samples.get(j).world[i];
                var fromStart = Math.min(1F, j == to ? dot : quaternionDot(a, q));
                var toEnd = Math.min(1F, quaternionDot(b, q));
                if (!(fromStart > MIN_ROTATION_DOT && toEnd > MIN_ROTATION_DOT)) return false;
                // A single SLERP can only move away from its start and toward its end.
                // acos is decreasing. Only a reversal needs the angular tolerance check.
                if (fromStart > minFromStart && Math.acos(fromStart) + REVERSAL_TOLERANCE < Math.acos(minFromStart)) return false;
                if (toEnd < maxToEnd && Math.acos(toEnd) > Math.acos(maxToEnd) + REVERSAL_TOLERANCE) return false;
                minFromStart = Math.min(minFromStart, fromStart);
                maxToEnd = Math.max(maxToEnd, toEnd);
            }
        }
        return true;
    }

    private static float quaternionDot(@NotNull Quaternionf a, @NotNull Quaternionf b) {
        return a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w;
    }

    private static void rotationSplits(@NotNull FloatSortedSet floats, @NotNull List<RotationFrame> samples) {
        var size = samples.size();
        var next = new int[size];
        var segments = new int[size];
        var unsafeTime = new double[size];

        for (int i = size - 2; i >= 0; i--) {
            var start = samples.get(i).time;
            unsafeTime[i] = Double.POSITIVE_INFINITY;

            for (int j = size - 1; j > i; j--) {
                var end = samples.get(j).time;
                if (!frameSpacing(start, end)) break;

                var count = segments[j] + 1;
                if (!isBetterSplit(unsafeTime[j], count, unsafeTime[i], segments[i])) continue;

                // The caller already rejected the full interval.
                var safe = (i != 0 || j != size - 1) && canInterpolateRotation(samples, i, j);
                var cost = unsafeTime[j] + (safe ? 0D : (double) end - start);

                if (!isBetterSplit(cost, count, unsafeTime[i], segments[i])) continue;

                unsafeTime[i] = cost;
                segments[i] = count;
                next[i] = j;

                // The direct edge was tried first. No remaining split can beat two safe segments.
                if (cost == 0 && count <= 2) break;
            }
        }

        for (int i = next[0]; i > 0 && i < size - 1; i = next[i]) {
            floats.add(samples.get(i).time);
        }
    }

    private static boolean isBetterSplit(double cost, int count, double currentCost, int currentCount) {
        return cost < currentCost || cost == currentCost && count < currentCount;
    }

    /**
     * Inserts a frame one Minecraft tick before the next tick-rounded keyframe on discontinuous channels.
     * The frame must be at or after both zero and the preceding tick-rounded keyframe.
     * <pre>{@code
     * generator.interpolateStep(frameTimes);
     * }</pre>
     *
     * @param floats the set of keyframe times to update
     * @since 1.15.2
     */
    public void interpolateStep(@NotNull FloatSortedSet floats) {
        for (var bone : bones) {
            if (bone.data == null) continue;
            interpolateStep(floats, bone.data.position());
            interpolateStep(floats, bone.data.rotation());
            interpolateStep(floats, bone.data.scale());
        }
    }

    private void interpolateStep(@NotNull FloatSortedSet floats, @NotNull List<KeyframePoint> points) {
        if (points.size() < 2) return;
        for (int i = 1; i < points.size(); i++) {
            var before = points.get(i - 1);
            if (before.isContinuous()) continue;
            var time = points.get(i).tickTime() - MINECRAFT_TICK_SECONDS;
            if (time < 0 || time - before.tickTime() < 0) continue;
            floats.add(time);
        }
    }

    private static void insertLerpFrame(@NotNull FloatSortedSet frames) {
        insertLerpFrame(frames, (float) BetterModel.config().lerpFrameTime() / MINECRAFT_TICKS_PER_SECOND);
    }

    private static void insertLerpFrame(@NotNull FloatSortedSet frames, float frame) {
        if (frame <= 0F) return;
        var first = 0F;
        var second = 0F;
        var iterator = new FloatArrayList(frames).iterator();
        while (iterator.hasNext()) {
            first = second;
            second = iterator.nextFloat();
            var max = (int) ((second - first) / frame);
            for (int i = 0; i < max; i++) {
                var add = fma(frame, i + 1, first);
                if (second - add < frame + FRAME_EPSILON) continue;
                frames.add(add);
            }
        }
    }
}
