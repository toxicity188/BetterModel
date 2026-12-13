/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.interpolator;

import com.google.gson.annotations.SerializedName;
import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.animation.keyframe.KeyframeVector;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static kr.toxicity.model.api.util.InterpolationUtil.*;

/**
 * Interpolator
 */
@ApiStatus.Internal
public enum VectorInterpolator {
    /**
     * Linear
     */
    @SerializedName("linear")
    LINEAR {
        @NotNull
        @Override
        public KeyframeVector interpolate(@NotNull List<KeyframePoint> points, int p2Index, float second) {
            var p1 = p2Index > 0 ? points.get(p2Index - 1) : points.getFirst();
            var p2 = points.get(p2Index);
            var startSecond = p1.second();
            var endSecond = p2.second();
            var a = alpha(startSecond, endSecond, second);

            return KeyframeVector.operate(
                p1.vector(lerp(startSecond, endSecond, a)),
                p2.vector(),
                (a1, a2) -> lerp(a1, a2, a)
            );
        }
    },
    /**
     * Catmullrom
     */
    @SerializedName("catmullrom")
    CATMULLROM {
        private static @NotNull KeyframePoint indexOf(@NotNull List<KeyframePoint> list, int index, int relative) {
            var i = index + relative;
            while (i < 0) i += list.size();
            return list.get(i % list.size());
        }

        @NotNull
        @Override
        public KeyframeVector interpolate(@NotNull List<KeyframePoint> points, int p2Index, float second) {
            var p0 = indexOf(points, p2Index, -2);
            var p1 = indexOf(points, p2Index, -1);
            var p2 = points.get(p2Index);
            var p3 = indexOf(points, p2Index, 1);

            var startSecond = p1.second();
            var endSecond = p2.second();
            var a = alpha(startSecond, endSecond, second);

            return KeyframeVector.operate(
                p0.vector(),
                p1.vector(lerp(startSecond, endSecond, a)),
                p2.vector(),
                p3.vector(),
                (a0, a1, a2, a3) -> catmull_rom(a0, a1, a2, a3, a)
            );
        }
    },
    /**
     * Bezier
     */
    @SerializedName("bezier")
    BEZIER {
        @NotNull
        @Override
        public KeyframeVector interpolate(@NotNull List<KeyframePoint> points, int p2Index, float second) {
            var p1 = p2Index > 0 ? points.get(p2Index - 1) : points.getFirst();
            var p2 = points.get(p2Index);

            var startSecond = p1.second();
            var endSecond = p2.second();
            var a = alpha(startSecond, endSecond, second);

            var p1b = p1.bezier();
            var p2b = p2.bezier();

            float xrt = p1b.x().rightTime(), xrv = p1b.x().rightValue(), xlt = p2b.x().leftTime(), xlv = p2b.x().leftValue();
            float yrt = p1b.y().rightTime(), yrv = p1b.y().rightValue(), ylt = p2b.y().leftTime(), ylv = p2b.y().leftValue();
            float zrt = p1b.z().rightTime(), zrv = p1b.z().rightValue(), zlt = p2b.z().leftTime(), zlv = p2b.z().leftValue();

            return KeyframeVector.operate(
                p1.vector(lerp(startSecond, endSecond, a)),
                p2.vector(),
                (x1, x2) -> bezier(a, x1, x2, xrt, xrv, xlt, xlv),
                (y1, y2) -> bezier(a, y1, y2, yrt, yrv, ylt, ylv),
                (z1, z2) -> bezier(a, z1, z2, zrt, zrv, zlt, zlv)
            );
        }
    },
    /**
     * Step
     */
    @SerializedName("step")
    STEP {
        @NotNull
        @Override
        public KeyframeVector interpolate(@NotNull List<KeyframePoint> points, int p2Index, float second) {
            return (p2Index > 0 ? points.get(p2Index - 1) : points.getFirst()).vector(second);
        }

        @Override
        public boolean isContinuous() {
            return false;
        }
    }
    ;

    /**
     * Interpolates vector
     * @param points points
     * @param p2Index p2 index
     * @param second the sample time in seconds
     * @return interpolated vector
     */
    @NotNull
    public abstract KeyframeVector interpolate(@NotNull List<KeyframePoint> points, int p2Index, float second);

    /**
     * Checks this interpolator is continuous
     * @return is continuous
     */
    public boolean isContinuous() {
        return true;
    }
}
