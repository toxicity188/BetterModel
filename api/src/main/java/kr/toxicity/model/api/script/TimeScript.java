/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.script;

import kr.toxicity.model.api.animation.Timed;
import kr.toxicity.model.api.tracker.Tracker;
import kr.toxicity.model.api.util.InterpolationUtil;
import org.jetbrains.annotations.NotNull;

/**
 * Script with time
 * @param time relative delay in seconds
 * @param script source script
 * @param ticks relative playback delay in Minecraft ticks
 */
public record TimeScript(
    float time,
    @NotNull AnimationScript script,
    int ticks
) implements AnimationScript, Timed {

    public static final TimeScript EMPTY = AnimationScript.EMPTY.time(0);

    /**
     * Keeps the supplied time in seconds and rounds the playback delay once.
     * <pre>{@code
     * var timed = new TimeScript(0.1F, script);
     * }</pre>
     *
     * @param time the interval in seconds
     * @param script the source script
     */
    public TimeScript(float time, @NotNull AnimationScript script) {
        this(time, script, InterpolationUtil.secondsToTicks(time));
    }

    /**
     * Schedules a script after a whole number of Minecraft ticks.
     * <pre>{@code
     * var timed = TimeScript.afterTicks(2, script);
     * }</pre>
     *
     * @param ticks the delay in ticks
     * @param script the source script
     * @return the timed script
     * @since 3.9.0
     */
    public static @NotNull TimeScript afterTicks(int ticks, @NotNull AnimationScript script) {
        return new TimeScript(InterpolationUtil.ticksToSeconds(ticks), script, ticks);
    }

    @Override
    public boolean isSync() {
        return script.isSync();
    }

    @Override
    public void accept(@NotNull Tracker tracker) {
        script.accept(tracker);
    }

    public @NotNull TimeScript time(float newTime) {
        if (time == newTime) return this;
        return new TimeScript(newTime, script);
    }
}
