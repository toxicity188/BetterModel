/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import it.unimi.dsi.fastutil.floats.FloatAVLTreeSet;
import it.unimi.dsi.fastutil.ints.IntAVLTreeSet;
import it.unimi.dsi.fastutil.ints.IntSortedSet;
import kr.toxicity.model.api.animation.AnimationKeyframe;
import kr.toxicity.model.api.animation.keyframe.Keyframe;
import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.animation.keyframe.KeyframeVector;
import kr.toxicity.model.api.bone.BoneName;
import kr.toxicity.model.api.data.Float3;
import kr.toxicity.model.api.data.blueprint.BlueprintAnimator.AnimatorData;
import kr.toxicity.model.api.data.blueprint.BlueprintElement.Group;
import kr.toxicity.model.api.util.InterpolationUtil;
import kr.toxicity.model.api.util.interpolator.VectorInterpolator;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static kr.toxicity.model.api.util.CollectionUtil.associate;
import static org.junit.jupiter.api.Assertions.*;

class AnimationGeneratorTest {
    @Test
    void reusesFixedVectorsAndCachesRuntimeVectorsPerSampleTime() {
        var fixed = point(0F, 90F, 0F, 0F);
        assertSame(fixed.vector(), fixed.vector(1F));

        var runtime = KeyframePoint.runtime(
            context -> KeyframeVector.of(Keyframe.of(context.animTime()), Keyframe.ZERO, Keyframe.ZERO),
            0.25F,
            KeyframePoint.EMPTY.bezier(),
            VectorInterpolator.LINEAR
        );
        var first = runtime.vector();
        assertEquals(0.25F, first.eval().x);
        assertEquals(0.75F, runtime.vector(0.75F).eval().x);
        assertSame(first, runtime.vector(0.25F));
    }

    @Test
    void interpolatesEarlierSegmentsAfterLaterSamples() {
        var sampler = InterpolationUtil.interpolatorFor(List.of(
            point(0, 0, 0, 0), point(1, 360, 0, 0), point(2, 0, 0, 0)
        ));
        assertEquals(90F, sampler.build(1.75F).vector().eval().x);
        assertEquals(90F, sampler.build(0.25F).vector().eval().x);
        assertEquals(360F, sampler.build(1F).vector().eval().x);
    }

    @Test
    void keepsOffGridSecondsForExplicitSampleTimes() {
        var samples = new FloatAVLTreeSet(new float[]{0.02F, 0.04F});
        var frames = AnimationKeyframe.buildSeconds(List.of(), axis(0.1F, 90), List.of(), false, samples);
        assertEquals(2, frames.size());
        assertEquals(0.02F, frames.getLast().second());
        assertEquals(0F, frames.getLast().tickTime());
        assertEquals(0, frames.getLast().tick());
        assertEquals(0.02F, frames.toEmpty().getLast().second());
    }

    @Test
    void separatesNearestTicksFromFlooredStepBoundaries() {
        assertEquals(0, InterpolationUtil.secondsToTicks(Math.nextDown(0.025F)));
        assertEquals(1, InterpolationUtil.secondsToTicks(0.025F));
        assertEquals(1, InterpolationUtil.secondsToTicks(Math.nextUp(0.025F)));
        assertEquals(0, InterpolationUtil.floorSecondsToTicks(0.025F));
        assertEquals(-1, InterpolationUtil.floorSecondsToTicks(-0.025F));
        assertEquals(0, InterpolationUtil.secondsToTicks(-0.025F));
        assertEquals(0.1F, InterpolationUtil.roundTick(0.08F));
        assertEquals(0.05F, InterpolationUtil.floorTick(0.08F));

        var step = point(0, 0, 0, 0, VectorInterpolator.STEP, KeyframePoint.EMPTY.bezier());
        var end = point(0.333F, 90, 0, 0);
        var bone = group("bone", Float3.ZERO);
        var data = data(bone, false, List.of(step, end));
        var generator = new AnimationGenerator(List.of(bone), associate(List.of(data), AnimatorData::name));
        var ticks = new IntAVLTreeSet(new int[]{0, end.tick()});
        generator.interpolateStep(ticks);
        assertArrayEquals(new int[]{0, 6, 7}, ticks.toIntArray());
        var frames = AnimationKeyframe.buildTicks(List.of(), data.rotation(), List.of(), false, ticks.toIntArray());
        assertTrue(frames.get(1).skipInterpolation());
        assertEquals(1, frames.getLast().tick());
        assertEquals(0.333F, end.second());
    }

    @Test
    void insertsLerpFramesWithoutOverflowAtTheLastTick() {
        var ticks = new IntAVLTreeSet(new int[]{0, Integer.MAX_VALUE - 1, Integer.MAX_VALUE});
        AnimationGenerator.insertLerpFrame(ticks, 1_000_000_000);
        assertArrayEquals(new int[]{0, 1_000_000_000, Integer.MAX_VALUE - 1, Integer.MAX_VALUE}, ticks.toIntArray());
    }

    @Test
    void insertsOnlyWholeLerpIntervalsAndSplitsLongTimelineRotations() {
        var ticks = new IntAVLTreeSet(new int[]{0, 6, 13});
        AnimationGenerator.insertLerpFrame(ticks, 0);
        assertArrayEquals(new int[]{0, 6, 13}, ticks.toIntArray());
        AnimationGenerator.insertLerpFrame(ticks, 3);
        assertArrayEquals(new int[]{0, 6, 9, 13}, ticks.toIntArray());

        var start = 1_000_000;
        var rotation = List.of(
            point(InterpolationUtil.ticksToSeconds(start), 0, 0, 0),
            point(InterpolationUtil.ticksToSeconds(start + 2), 270, 0, 0)
        );
        var bone = group("bone", Float3.ZERO);
        var generator = new AnimationGenerator(List.of(bone), associate(List.of(data(bone, false, rotation)), AnimatorData::name));
        var samples = new IntAVLTreeSet(new int[]{start, start + 2});
        generator.interpolateRotation(samples);
        assertArrayEquals(new int[]{start, start + 1, start + 2}, samples.toIntArray());
        var frames = AnimationKeyframe.buildTicks(List.of(), rotation, List.of(), false, samples.toIntArray());
        assertEquals(start, frames.get(0).tick());
        assertEquals(1, frames.get(1).tick());
        assertEquals(0.05F, frames.getLast().second());
        assertEquals(1, frames.toEmpty().getLast().tick());
    }

    @Test
    void samplesAndInsertsEveryRequiredTick() {
        var bone = group("bone", Float3.ZERO);
        for (int ticks : new int[]{1, 2, 3, 5, 14}) {
            var end = InterpolationUtil.ticksToSeconds(ticks);
            var frames = split(ticks, bone, data(bone, false, axis(end, ticks * 150))).toIntArray();
            assertEquals(ticks + 1, frames.length);
            for (int i = 0; i <= ticks; i++) assertEquals(i, frames[i]);
        }
    }

    @Test
    void roundsPlaybackEndpointsAndSamplesTheOriginalRotationCurve() {
        var bone = group("bone", Float3.ZERO);
        var near = axis(0.09999999F, 270);
        assertArrayEquals(new int[]{0, 1, 2}, split(2, bone, data(bone, false, near)).toIntArray());
        var rotation = List.of(point(0.13F, 0, 0, 0), point(0.26F, 270, 0, 0));
        assertArrayEquals(new int[]{0, 3, 4, 5}, split(5, bone, data(bone, false, rotation)).toIntArray());
        assertEquals(0.13F, rotation.getFirst().second());
        assertEquals(0.26F, rotation.getLast().second());
    }

    @Test
    void matchesOriginalTimelineAcrossStaticParentsAndShortGaps() {
        var bind = new Float3(13, 19, -32);
        var child = group("child", bind);
        var parent = group("parent", bind, child);
        var root = group("root", bind, group("static", bind, child));
        var turns = List.of(
            KeyframePoint.EMPTY,
            point(1, 360, 60, -90),
            point(1.05F, 15, 0, 20),
            point(1.55F, -355, 0, 20)
        );
        var rotation = List.of(KeyframePoint.EMPTY, point(1, -240, 10, 150));
        var local = data(child, false, rotation);
        var global = data(child, true, rotation);
        // Exact split choices from the original generator, including the tie break after the one-tick gap.
        assertArrayEquals(
            new int[]{0, 7, 15, 20, 21, 25, 29, 31},
            split(31, parent, data(parent, false, turns), local).toIntArray()
        );
        var expected = new int[]{0, 8, 16, 20, 21, 25, 29, 31};
        assertArrayEquals(expected, split(31, parent, data(parent, false, turns), global).toIntArray());
        assertArrayEquals(expected, split(31, root, data(root, false, turns), local).toIntArray());
    }

    @Test
    void skipsIntermediateTicksWhenBothEndpointsAreSafe() {
        var bone = group("bone", Float3.ZERO);
        var pulse = KeyframePoint.runtime(context -> KeyframeVector.of(
            Keyframe.of(context.animTime() == 0.25F ? 160F : 0F), Keyframe.ZERO, Keyframe.ZERO
        ), 0F, KeyframePoint.EMPTY.bezier(), VectorInterpolator.LINEAR);
        var frames = split(20, bone, data(bone, false, List.of(pulse, point(1F, 0, 0, 0))));
        assertArrayEquals(new int[]{0, 20}, frames.toIntArray());
    }

    @Test
    void insertsTheMinimumForSingleAxisTurns() {
        var bone = group("bone", Float3.ZERO);
        for (int angle : new int[]{90, 179, 180, 270, 360, 720}) {
            var rotation = axis(1, angle);
            var frames = split(20, bone, data(bone, false, rotation));
            var count = angle == 720 ? 4 : angle == 360 ? 2 : angle >= 180 ? 1 : 0;
            assertEquals(count + 2, frames.size(), () -> "Angle " + angle + ": " + frames);
            assertSafeXAxisSegments(frames, rotation);
        }
    }

    @Test
    void keepsTheSignedTurnsOnBothSidesOfAnExplicitKeyframe() {
        var bone = group("bone", Float3.ZERO);
        var rotation = List.of(KeyframePoint.EMPTY, point(1, 360, 0, 0), point(2, 0, 0, 0));
        var frames = split(40, bone, data(bone, false, rotation));
        assertEquals(7, frames.size());
        assertSafeXAxisSegments(frames, rotation);

        var interpolator = InterpolationUtil.interpolatorFor(rotation);
        var previous = 0F;
        for (int tick : frames) {
            var second = InterpolationUtil.ticksToSeconds(tick);
            if (second == 0F) continue;
            var angle = interpolator.build(second).vector().eval().x;
            assertTrue(second <= 1F ? angle > previous : angle < previous);
            previous = angle;
        }
    }

    @Test
    void composesParentFirstAndRespectsGlobalRotation() {
        var child = group("child", Float3.ZERO);
        var parent = group("parent", Float3.ZERO, child);
        var parentData = data(parent, false, List.of(KeyframePoint.EMPTY, point(1, 0, 0, 155)));
        var rotation = List.of(KeyframePoint.EMPTY, point(1, 120, 0, 60));
        assertEquals(3, split(20, parent, parentData, data(child, false, rotation)).size());
        assertEquals(2, split(20, parent, parentData, data(child, true, rotation)).size());
    }

    @Test
    void ignoresLargeEulerChangesThatCancelAtTheBindPose() {
        var bone = group("bone", new Float3(0, 90, 0));
        var rotation = List.of(KeyframePoint.EMPTY, point(1, 720, 0, 720));
        assertEquals(2, split(20, bone, data(bone, false, rotation)).size());
    }

    @Test
    void findsOneUnevenSplitWhenTheTimeMidpointWouldReverse() {
        var bone = group("bone", Float3.ZERO);
        var zero = new Vector3f();
        var rotation = List.of(
            point(0, 0, 0, 0, VectorInterpolator.BEZIER,
                new KeyframePoint.BezierConfig(zero, zero, new Vector3f(1F / 3, 0, 0), new Vector3f(270, 0, 0))),
            point(1, 270, 0, 0, VectorInterpolator.LINEAR,
                new KeyframePoint.BezierConfig(new Vector3f(-1F / 3, 0, 0), zero, zero, zero))
        );
        var interpolate = InterpolationUtil.interpolatorFor(rotation);
        assertTrue(interpolate.build(0.5F).vector().eval().x > 180F);
        var frames = split(20, bone, data(bone, false, rotation));
        assertEquals(3, frames.size());
        assertSafeXAxisSegments(frames, rotation);
    }

    @Test
    void usesSharedTimesAndKeepsAtLeastOneTickBetweenNewFrames() {
        var child = group("child", Float3.ZERO);
        var parent = group("parent", Float3.ZERO, child);
        var rotation = axis(0.1F, 270);
        assertArrayEquals(new int[]{0, 1, 2},
            split(2, parent, data(parent, false, rotation), data(child, true, rotation)).toIntArray());
        assertEquals(2, split(1, parent, data(parent, false, axis(0.074F, 270))).size());
    }

    @Test
    void sharesTheExistingStepFrameTime() {
        var bone = group("bone", Float3.ZERO);
        var rotation = List.of(
            point(0, 0, 0, 0, VectorInterpolator.STEP, KeyframePoint.EMPTY.bezier()), point(1, 270, 0, 0)
        );
        assertArrayEquals(new int[]{0, 19, 20}, split(20, bone, data(bone, false, rotation)).toIntArray());
    }

    private static void assertSafeXAxisSegments(IntSortedSet frames, List<KeyframePoint> rotation) {
        var interpolate = InterpolationUtil.interpolatorFor(rotation);
        var previous = 0F;
        for (int tick : frames) {
            var second = InterpolationUtil.ticksToSeconds(tick);
            var angle = interpolate.build(second).vector().eval().x;
            assertTrue(Math.abs(angle - previous) < 179.9F, () -> "Unsafe frame at " + second);
            previous = angle;
        }
    }

    @Test
    void evaluatesOnlyEndpointsUnlessTheRotationNeedsTickSamples() {
        var bone = group("bone", Float3.ZERO);
        for (int angle : new int[]{90, 270, 720}) {
            var evaluated = new FloatAVLTreeSet();
            var end = point(1F, angle, 0, 0);
            var start = KeyframePoint.runtime(context -> {
                evaluated.add(context.animTime());
                return KeyframeVector.ZERO;
            }, 0F, KeyframePoint.EMPTY.bezier(), VectorInterpolator.LINEAR);
            split(20, bone, data(bone, false, List.of(start, end)));
            // The end point is evaluated separately. The start supplies every interior linear sample.
            assertEquals(angle == 90 ? 1 : 20, evaluated.size());
            for (float second : evaluated) assertEquals(InterpolationUtil.roundTick(second), second);
        }
    }

    private static IntSortedSet split(int lengthTicks, Group root, AnimatorData... data) {
        var generator = new AnimationGenerator(List.of(root), associate(data, AnimatorData::name));
        var frames = new IntAVLTreeSet();
        Arrays.stream(data).flatMap(AnimatorData::allPoints).forEach(point -> frames.add(point.tick()));
        frames.add(0);
        frames.add(lengthTicks);
        generator.interpolateRotation(frames);
        generator.interpolateStep(frames);
        return frames;
    }

    private static Group group(String name, Float3 rotation, BlueprintElement... children) {
        return new Group(UUID.randomUUID(), new BoneName(Set.of(), name, name), Float3.ZERO, rotation, List.of(children), true);
    }

    private static AnimatorData data(Group bone, boolean global, List<KeyframePoint> rotation) {
        return new AnimatorData(bone.name(), List.of(), List.of(), rotation, global);
    }

    private static List<KeyframePoint> axis(float second, float angle) {
        return List.of(KeyframePoint.EMPTY, point(second, angle, 0, 0));
    }

    private static KeyframePoint point(float second, float x, float y, float z) {
        return point(second, x, y, z, VectorInterpolator.LINEAR, KeyframePoint.EMPTY.bezier());
    }

    private static KeyframePoint point(float second, float x, float y, float z,
                                       VectorInterpolator interpolation, KeyframePoint.BezierConfig handles) {
        return KeyframePoint.fixed(
            KeyframeVector.of(Keyframe.of(x), Keyframe.of(y), Keyframe.of(z)),
            second,
            handles,
            interpolation
        );
    }
}
