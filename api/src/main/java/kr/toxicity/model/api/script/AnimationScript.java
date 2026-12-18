/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.script;

import kr.toxicity.model.api.tracker.Tracker;
import org.jetbrains.annotations.Contract;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Animation script
 */
public interface AnimationScript extends Consumer<Tracker> {

    /**
     * Empty script
     */
    AnimationScript EMPTY = of(_ -> {});

    @Override
    void accept(Tracker tracker);

    /**
     * Checks this script should be called in tick thread
     * @return requires tick thread
     */
    boolean isSync();

    /**
     * Wraps a callback for execution by the animation thread.
     * @param source the callback to invoke with the active tracker
     * @return script
     */
    @Contract(value = "_ -> new", pure = true)
    static AnimationScript of(Consumer<Tracker> source) {
        return of(false, source);
    }

    /**
     * Wraps a callback and records whether playback should schedule it on the owning tick thread.
     * @param isSync should be called in tick thread
     * @param source the callback to invoke with the active tracker
     * @return script
     */
    @Contract(value = "_, _ -> new", pure = true)
    static AnimationScript of(boolean isSync, Consumer<Tracker> source) {
        Objects.requireNonNull(source);
        return new AnimationScript() {
            @Override
            public boolean isSync() {
                return isSync;
            }

            @Override
            public void accept(Tracker tracker) {
                source.accept(tracker);
            }
        };
    }

    /**
     * Composes callbacks in list order. The combined script requests synchronous execution
     * if any component requires it.
     * @param scriptList scripts in execution order
     * @return {@link #EMPTY} for an empty list, the sole script for one entry, or a combined script
     */
    static AnimationScript of(List<AnimationScript> scriptList) {
        return switch (scriptList.size()) {
            case 0 -> EMPTY;
            case 1 -> scriptList.getFirst();
            default -> {
                var sync = false;
                Consumer<Tracker> consumer = EMPTY;
                for (AnimationScript script : scriptList) {
                    if (script == EMPTY) continue;
                    sync |= script.isSync();
                    consumer = consumer == EMPTY ? script : consumer.andThen(script);
                }
                yield of(sync, consumer);
            }
        };
    }
}
