/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import kr.toxicity.model.api.util.InterpolationUtil;
import kr.toxicity.model.api.util.MathUtil;
import org.jetbrains.annotations.NotNull;

/**
 * Object with keyframe time
 */
public interface Timed extends Comparable<Timed> {

    default int compareTo(@NotNull Timed o) {
        return MathUtil.FRAME_COMPARATOR.compare(second(), o.second());
    }

    /**
     * Returns the source time or playback interval in seconds.
     * <pre>{@code
     * float second = point.second();
     * }</pre>
     *
     * @return time in seconds
     * @since 3.9.0
     */
    float second();

    /**
     * @return time in seconds
     * @deprecated Use {@link #second()} for the same value in seconds.
     */
    @Deprecated(since = "3.9.0")
    default float time() {
        return second();
    }

    /**
     * Returns the nearest absolute tick for a source point or the relative delay for a playback frame.
     * <pre>{@code
     * int delayTicks = progress.tick();
     * }</pre>
     *
     * @return time in Minecraft ticks
     * @since 3.9.0
     */
    default int tick() {
        return InterpolationUtil.secondsToTicks(second());
    }

    /**
     * Returns this time in seconds, rounded to the nearest 50 ms Minecraft tick.
     * <pre>{@code
     * float roundedSecond = keyframe.tickTime();
     * }</pre>
     *
     * @return the rounded time in seconds
     * @since 3.7.2
     */
    default float tickTime() {
        return InterpolationUtil.ticksToSeconds(tick());
    }
}
