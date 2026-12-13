/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.animation.keyframe.KeyframeVector;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

import java.util.List;

import static kr.toxicity.model.api.util.MathUtil.*;

/**
 * Interpolation util
 */
@ApiStatus.Internal
public final class InterpolationUtil {

    /**
     * No initializer
     */
    private InterpolationUtil() {
        throw new RuntimeException();
    }

    /**
     * Creates a vector sampler for nondecreasing sample times in seconds.
     * For a track with at least two points, the sampler flags a discontinuous transition
     * at the next keyframe's floored tick. Samples past the last point use that point's continuity.
     * <pre>{@code
     * var sampler = InterpolationUtil.interpolatorFor(points);
     * var sample = sampler.build(0.05F);
     * }</pre>
     *
     * @param vectors keyframe points in time order
     * @return the vector sampler with interpolation flags
     */
    public static @NotNull VectorPointBuilder interpolatorFor(@NotNull List<KeyframePoint> vectors) {
        var last = vectors.isEmpty() ? KeyframePoint.EMPTY : vectors.getLast();
        return vectors.size() < 2 ? second -> new VectorResult(last.vector(second)) : second -> {
            if (second > last.second()) return new VectorResult(last.vector(second), !last.isContinuous());
            int low = 0;
            int high = vectors.size() - 1;
            while (low < high) {
                int mid = (low + high) >>> 1;
                if (vectors.get(mid).second() < second) {
                    low = mid + 1;
                } else {
                    high = mid;
                }
            }
            var i = low;
            var p1 = i == 0 ? KeyframePoint.EMPTY : vectors.get(i - 1);
            var p2 = vectors.get(i);
            var endSecond = p2.second();
            return new VectorResult(
                second == endSecond ? p2.vector() : p1.interpolator().interpolate(vectors, i, second),
                !p1.isContinuous() && second == floorTick(endSecond)
            );
        };
    }

    /**
     * Converts seconds to the nearest Minecraft tick, rounding ties toward positive infinity.
     * <pre>{@code
     * int tick = InterpolationUtil.secondsToTicks(0.08F); // 2
     * }</pre>
     *
     * @param seconds time in seconds
     * @return the nearest tick
     * @since 3.9.0
     */
    public static int secondsToTicks(float seconds) {
        return Math.round(seconds / MINECRAFT_TICK_SECONDS);
    }

    /**
     * Returns the tick at or immediately before the given time.
     * <pre>{@code
     * int tick = InterpolationUtil.floorSecondsToTicks(0.08F); // 1
     * }</pre>
     *
     * @param seconds time in seconds
     * @return the floored tick
     * @since 3.9.0
     */
    public static int floorSecondsToTicks(float seconds) {
        return (int) Math.floor(seconds / MINECRAFT_TICK_SECONDS);
    }

    /**
     * Converts a Minecraft tick to a sample time.
     * <pre>{@code
     * float seconds = InterpolationUtil.ticksToSeconds(2); // 0.10
     * }</pre>
     *
     * @param ticks time in Minecraft ticks
     * @return time in seconds
     * @since 3.9.0
     */
    public static float ticksToSeconds(int ticks) {
        return ticks * MINECRAFT_TICK_SECONDS;
    }

    /**
     * Rounds a time to the nearest 50 ms Minecraft tick. Half-ticks round toward positive infinity.
     * <pre>{@code
     * float second = InterpolationUtil.roundTick(0.08F); // 0.10 seconds
     * }</pre>
     *
     * @param second the time in seconds
     * @return the rounded time in seconds
     * @since 3.7.2
     */
    public static float roundTick(float second) {
        return ticksToSeconds(secondsToTicks(second));
    }

    /**
     * Rounds a time down to a 50 ms Minecraft tick.
     * <pre>{@code
     * float second = InterpolationUtil.floorTick(0.08F); // 0.05 seconds
     * }</pre>
     *
     * @param second the time in seconds
     * @return the rounded-down time in seconds
     * @since 3.7.2
     */
    public static float floorTick(float second) {
        return ticksToSeconds(floorSecondsToTicks(second));
    }

    /**
     * Finds alpha value
     * @param p0 p0
     * @param p1 p1
     * @param alpha target value between p0 and p1
     * @return alpha (0..1)
     */
    public static float alpha(float p0, float p1, float alpha) {
        var div = p1 - p0;
        return div == 0 ? 0 : (alpha - p0) / div;
    }

    /**
     * Lerps two point
     * @param p0 p0
     * @param p1 p1
     * @param alpha alpha
     * @return lerped vector
     */
    public static @NotNull Vector3f lerp(@NotNull Vector3f p0, @NotNull Vector3f p1, float alpha) {
        return lerp(p0, p1, alpha, new Vector3f());
    }

    /**
     * Lerps two point
     * @param p0 p0
     * @param p1 p1
     * @param alpha alpha
     * @param dest destination vector
     * @return lerped vector
     */
    public static @NotNull Vector3f lerp(@NotNull Vector3f p0, @NotNull Vector3f p1, float alpha, @NotNull Vector3f dest) {
        dest.x = lerp(p0.x, p1.x, alpha);
        dest.y = lerp(p0.y, p1.y, alpha);
        dest.z = lerp(p0.z, p1.z, alpha);
        return dest;
    }

    /**
     * Lerps two point
     * @param p0 p0
     * @param p1 p1
     * @param alpha alpha
     * @return lerped point
     */
    public static float lerp(float p0, float p1, float alpha) {
        return fma(p1 - p0, alpha, p0);
    }

    private static float cubicBezier(float p0, float p1, float p2, float p3, float t) {
        var u = 1.0F - t;
        var uu = u * u;
        var tt = t * t;
        var uuu = uu * u;
        var utt = u * tt;
        var uut = uu * t;
        var ttt = tt * t;
        return fma(uuu, p0, fma(3.0F * uut, p1, fma(3.0F * utt, p2, ttt * p3)));
    }

    private static float derivativeBezier(float p1, float p2, float t) {
        var u = 1.0F - t;
        var uu = u * u;
        var ut = u * t;
        var tt = t * t;
        return fma(3.0F * uu, p1, fma(6.0F * ut, p2 - p1, 3.0F * tt * (1 - p2)));
    }

    private static float solveBezierTForTime(float normalizedTime, float h1, float h2) {
        var t = 0.5F;
        var maxIterations = 20;
        for (int i = 0; i < maxIterations; i++) {
            var bezTime = cubicBezier(0, h1, h2, 1, t);
            var derivative = derivativeBezier(h1, h2, t);
            var error = bezTime - normalizedTime;
            if (Math.abs(error) < FLOAT_COMPARISON_EPSILON) {
                return t;
            }
            if (derivative != 0) {
                t -= error / derivative;
            }
            t = Math.clamp(t, 0F, 1F);
        }

        return t;
    }

    /**
     * Interpolates a scalar channel with a cubic Bézier curve, solving the time curve first.
     *
     * @param alpha normalized sample time between the two keyframes
     * @param start the starting value
     * @param end the ending value
     * @param bezierRightTime the outgoing handle time offset from the start
     * @param bezierRightValue the outgoing handle value offset from the start
     * @param bezierLeftTime the incoming handle time offset from the end
     * @param bezierLeftValue the incoming handle value offset from the end
     * @return the interpolated value
     */
    @Contract(pure = true)
    public static float bezier(
        float alpha,
        float start,
        float end,
        float bezierRightTime,
        float bezierRightValue,
        float bezierLeftTime,
        float bezierLeftValue
    ) {
        return cubicBezier(start, start + bezierRightValue, end + bezierLeftValue, end, solveBezierTForTime(
            alpha,
            bezierRightTime,
            1 + bezierLeftTime
        ));
    }

    /**
     * Interpolates a scalar channel on the Catmull–Rom segment between two keyframes.
     *
     * @param p0 the value before the segment
     * @param p1 the starting value
     * @param p2 the ending value
     * @param p3 the value after the segment
     * @param t the normalized position within the segment
     * @return the interpolated value
     */
    @Contract(pure = true)
    public static float catmull_rom(
        float p0,
        float p1,
        float p2,
        float p3,
        float t
    ) {
        var t2 = t * t;
        var t3 = t2 * t;
        return 0.5F * fma(t3, fma(-1F, p0, fma(3F, p1, fma(-3F, p2, p3))), fma(t2, fma(2F, p0, fma(-5F, p1, fma(4F, p2, -p3))), fma(t, -p0 + p2, 2F * p1)));
    }

    /**
     * Vector point builder
     */
    @FunctionalInterface
    public interface VectorPointBuilder {
        /**
         * Samples the vector at the specified time.
         * @param second the sample time in seconds
         * @return interpolated vector
         */
        @NotNull VectorResult build(float second);
    }

    /**
     * Vector result
     * @param vector vector
     * @param skipInterpolation skip interpolation
     */
    public record VectorResult(@NotNull KeyframeVector vector, boolean skipInterpolation) {
        /**
         * Vector result
         * @param vector vector
         */
        public VectorResult(@NotNull KeyframeVector vector) {
            this(vector, false);
        }
    }
}
