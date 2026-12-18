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
import lombok.Value;
import lombok.experimental.Accessors;
import org.jetbrains.annotations.Contract;

/**
 * A script with a relative playback delay.
 * <pre>{@code
 * var timed = TimeScript.afterTicks(2, script);
 * }</pre>
 */
@Value
@Accessors(fluent = true)
public class TimeScript implements AnimationScript, Timed {

    /**
     * An empty script with no delay.
     */
    public static final TimeScript EMPTY = afterTicks(0, AnimationScript.EMPTY);

    float second;
    int tick;
    AnimationScript script;

    private TimeScript(float second, int tick, AnimationScript script) {
        this.second = second;
        this.tick = tick;
        this.script = script;
    }

    /**
     * Preserves the supplied seconds and rounds the playback delay to the nearest tick.
     * <pre>{@code
     * var timed = TimeScript.afterSeconds(0.08F, script);
     * }</pre>
     *
     * @param seconds the delay in seconds
     * @param script the source script
     * @return the timed script
     * @since 3.9.0
     */
    @Contract(value = "_, _ -> new", pure = true)
    public static TimeScript afterSeconds(float seconds, AnimationScript script) {
        return new TimeScript(seconds, InterpolationUtil.secondsToTicks(seconds), script);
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
    @Contract(value = "_, _ -> new", pure = true)
    public static TimeScript afterTicks(int ticks, AnimationScript script) {
        return new TimeScript(InterpolationUtil.ticksToSeconds(ticks), ticks, script);
    }

    @Override
    public boolean isSync() {
        return script.isSync();
    }

    @Override
    public void accept(Tracker tracker) {
        script.accept(tracker);
    }
}
