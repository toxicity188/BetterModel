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
import org.joml.Vector3f;

import java.util.List;

import static kr.toxicity.model.api.util.MathUtil.*;

/**
 * Samples animation tracks, converts between seconds and Minecraft ticks, and
 * evaluates linear, cubic Bézier and Catmull–Rom curves.
 * <pre>{@code
 * var sampler = InterpolationUtil.interpolatorFor(points);
 * var sample = sampler.build(InterpolationUtil.ticksToSeconds(2));
 * }</pre>
 */
@ApiStatus.Internal
public final class InterpolationUtil {

    /**
     * Prevents instantiation of this utility class.
     */
    private InterpolationUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Creates a sampler that searches a time-ordered track for each requested time in seconds.
     * The sampler retains the list. Keep its contents and order unchanged while sampling.
     * <p>
     * An empty track yields the zero vector. A single point supplies its vector at the
     * requested time. In both cases, {@code skipInterpolation()} on the returned
     * {@link VectorResult} is {@code false}.
     * <p>
     * For longer tracks, an exact match uses the first point at that time. Between points,
     * the earlier point selects the interpolation mode. Before the first point, both
     * endpoints of the linear segment use that point. After the last point, the sampler
     * evaluates the last point at the requested time.
     * <p>
     * A step segment flags the sample at the ending point's {@linkplain #floorTick(float) floored tick}
     * to skip display interpolation. Samples past the last point carry its step flag.
     * <pre>{@code
     * var sampler = InterpolationUtil.interpolatorFor(points);
     * var sample = sampler.build(0.05F);
     * }</pre>
     *
     * @param vectors keyframe points in nondecreasing time order
     * @return a sampler that supplies a vector and a display interpolation flag
     */
    public static VectorPointBuilder interpolatorFor(List<KeyframePoint> vectors) {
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
     * Returns the tick at or immediately before the given time, rounding toward negative infinity.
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
     * Converts a Minecraft tick to a sample time using 50 milliseconds per tick.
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
     * Computes the relative position of a value along the interval from {@code p0} to {@code p1}.
     * Values outside the interval can produce results below zero or above one.
     * <pre>{@code
     * float fraction = InterpolationUtil.alpha(2F, 6F, 3F); // 0.25
     * }</pre>
     *
     * @param p0 the value at fraction zero
     * @param p1 the value at fraction one
     * @param alpha the value to normalize
     * @return {@code (alpha - p0) / (p1 - p0)}, or zero if the endpoints coincide
     */
    public static float alpha(float p0, float p1, float alpha) {
        var div = p1 - p0;
        return div == 0 ? 0 : (alpha - p0) / div;
    }

    /**
     * Linearly interpolates each component into a new vector, leaving both inputs unchanged.
     * Fractions outside {@code [0, 1]} extrapolate beyond the endpoints.
     * <pre>{@code
     * var midpoint = InterpolationUtil.lerp(from, to, 0.5F);
     * }</pre>
     *
     * @param p0 the starting vector
     * @param p1 the ending vector
     * @param alpha the fraction from the start to the end
     * @return a new vector containing the interpolated components
     */
    public static Vector3f lerp(Vector3f p0, Vector3f p1, float alpha) {
        return lerp(p0, p1, alpha, new Vector3f());
    }

    /**
     * Writes the linear interpolation of each component into {@code dest}.
     * The destination may be either input vector. Fractions outside {@code [0, 1]} extrapolate.
     * <pre>{@code
     * InterpolationUtil.lerp(from, to, 0.5F, from);
     * }</pre>
     *
     * @param p0 the starting vector
     * @param p1 the ending vector
     * @param alpha the fraction from the start to the end
     * @param dest the vector to overwrite
     * @return the same {@code dest} instance
     */
    public static Vector3f lerp(Vector3f p0, Vector3f p1, float alpha, Vector3f dest) {
        dest.x = lerp(p0.x, p1.x, alpha);
        dest.y = lerp(p0.y, p1.y, alpha);
        dest.z = lerp(p0.z, p1.z, alpha);
        return dest;
    }

    /**
     * Linearly interpolates between two scalar values.
     * Fractions outside {@code [0, 1]} extrapolate beyond the endpoints.
     * <pre>{@code
     * float value = InterpolationUtil.lerp(2F, 6F, 0.25F); // 3.0
     * }</pre>
     *
     * @param p0 the starting value
     * @param p1 the ending value
     * @param alpha the fraction from the start to the end
     * @return {@code p0 + (p1 - p0) * alpha}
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
     * Evaluates a scalar cubic Bézier curve at a precomputed parameter {@code t}.
     * Reuse the same parameter when the endpoint values change at runtime.
     * <pre>{@code
     * float t = InterpolationUtil.bezierTime(0.5F, 0.25F, -0.1F);
     * float value = InterpolationUtil.bezier(start, end, 2F, -1F, t);
     * }</pre>
     *
     * @param start the starting value
     * @param end the ending value
     * @param bezierRightValue the outgoing handle value offset from the start
     * @param bezierLeftValue the incoming handle value offset from the end
     * @param bezierTime the curve parameter returned by {@link #bezierTime(float, float, float)}
     * @return the interpolated value
     * @since 3.9.0
     */
    @Contract(pure = true)
    public static float bezier(
        float start,
        float end,
        float bezierRightValue,
        float bezierLeftValue,
        float bezierTime
    ) {
        return cubicBezier(start, start + bezierRightValue, end + bezierLeftValue, end, bezierTime);
    }

    /**
     * Uses Newton–Raphson iteration to find the parameter {@code t} at which the cubic
     * Bézier time curve reaches {@code alpha}. The result depends only on the sample
     * time and the time handles, so each axis can compute it once per sample.
     * <pre>{@code
     * float t = InterpolationUtil.bezierTime(0.5F, 0.25F, -0.1F);
     * }</pre>
     *
     * @param alpha normalized sample time between the two keyframes
     * @param bezierRightTime the outgoing handle time offset from the start (0)
     * @param bezierLeftTime the incoming handle time offset from the end (1)
     * @return the estimated curve parameter in {@code [0, 1]}
     * @since 3.9.0
     */
    @Contract(pure = true)
    public static float bezierTime(
        float alpha,
        float bezierRightTime,
        float bezierLeftTime
    ) {
        return solveBezierTForTime(
            alpha,
            bezierRightTime,
            1 + bezierLeftTime
        );
    }

    /**
     * Evaluates the uniform Catmull–Rom segment from {@code p1} to {@code p2}.
     * The neighboring values {@code p0} and {@code p3} determine the endpoint tangents.
     * The curve can overshoot the endpoint values even for {@code t} in {@code [0, 1]}.
     * <pre>{@code
     * float value = InterpolationUtil.catmull_rom(0F, 1F, 2F, 3F, 0.5F); // 1.5
     * }</pre>
     *
     * @param p0 the value before the segment
     * @param p1 the starting value
     * @param p2 the ending value
     * @param p3 the value after the segment
     * @param t the unclamped segment fraction, with zero at {@code p1} and one at {@code p2}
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
     * Samples a vector track at a time in seconds. The resulting vector may still
     * depend on values supplied during animation playback.
     * <pre>{@code
     * VectorPointBuilder sampler = InterpolationUtil.interpolatorFor(points);
     * }</pre>
     */
    @FunctionalInterface
    public interface VectorPointBuilder {
        /**
         * Builds a sample at the requested animation time.
         * <pre>{@code
         * var sample = sampler.build(0.25F);
         * }</pre>
         *
         * @param second the sample time in seconds
         * @return the vector and its display interpolation flag
         */
        VectorResult build(float second);
    }

    /**
     * Pairs a sampled vector with the display interpolation setting for its frame.
     * <pre>{@code
     * var sample = new VectorResult(vector, true);
     * }</pre>
     *
     * @param vector the sampled vector, which may contain runtime expressions
     * @param skipInterpolation whether the display should apply the frame immediately
     */
    public record VectorResult(KeyframeVector vector, boolean skipInterpolation) {
        /**
         * Creates a sample that allows display interpolation.
         * <pre>{@code
         * var sample = new VectorResult(vector);
         * }</pre>
         *
         * @param vector the sampled vector
         */
        public VectorResult(KeyframeVector vector) {
            this(vector, false);
        }
    }
}
