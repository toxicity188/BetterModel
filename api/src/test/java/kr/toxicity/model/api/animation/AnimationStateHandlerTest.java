/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import kr.toxicity.model.api.script.AnimationScript;
import kr.toxicity.model.api.script.TimeScript;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static kr.toxicity.model.api.animation.AnimationIterator.Type.*;
import static org.junit.jupiter.api.Assertions.*;

class AnimationStateHandlerTest {

    private final AnimationStateHandler<TimeScript> state = new AnimationStateHandler<>(TimeScript.EMPTY, (_, _) -> {});

    @Test
    @SuppressWarnings("deprecation")
    void factoriesPreserveSecondsAndExactTicks() {
        var script = TimeScript.afterSeconds(0.08F, AnimationScript.EMPTY);
        var progress = AnimationProgress.emptySeconds(0.08F, true, false);
        for (Timed value : List.of(script, progress, AnimationProgress.emptyStorageSeconds(0.08F).getLast())) {
            assertEquals(0.08F, value.second());
            assertEquals(value.second(), value.time());
            assertEquals(0.1F, value.tickTime());
            assertEquals(2, value.tick());
        }
        assertTrue(progress.skipInterpolation());
        assertFalse(progress.globalRotation());

        // This tick cannot survive a round trip through float seconds.
        int tick = 16_777_217;
        var exact = AnimationProgress.emptyTicks(tick, false, true);
        assertTrue(exact.globalRotation());
        assertEquals(tick, exact.tick());
        assertEquals(tick, TimeScript.afterTicks(tick, AnimationScript.EMPTY).tick());
        assertEquals(tick, AnimationProgress.emptyStorageTicks(tick).getLast().tick());
        assertEquals(0, AnimationProgress.emptyStorageTicks(0).getLast().tick());
    }

    @Test
    void roundsSpeedOnceAndKeepsStartAndEndUnscaled() {
        var first = TimeScript.afterTicks(0, AnimationScript.EMPTY);
        var second = TimeScript.afterTicks(3, AnimationScript.EMPTY);
        var frames = TimedStorage.listOf(List.of(first, second));
        var removed = new AtomicBoolean();
        state.addAnimation("once", PLAY_ONCE.create(frames), new AnimationModifier(2, 3, 2F), () -> removed.set(true));
        assertTrue(state.tick());
        assertEquals(2, state.frameTicks());
        assertEquals(1F, state.progress());
        assertFalse(state.tick());
        assertEquals(0.5F, state.progress());
        assertTrue(state.tick());
        assertSame(second, state.afterKeyframe());
        assertEquals(2, state.getDelayTicks());
        assertFalse(state.tick());
        assertEquals(0.5F, state.progress());
        assertTrue(state.tick());
        assertSame(TimeScript.EMPTY, state.afterKeyframe());
        assertEquals(3, state.frameTicks());
        assertFalse(state.tick());
        assertFalse(state.tick());
        assertFalse(removed.get());
        assertTrue(state.tick());
        assertTrue(removed.get());
        assertEquals(0, state.frameTicks());
        assertEquals(0F, state.progress());
    }

    @Test
    void advancesOncePerTickEvenWhenSpeedRoundsDelayToZero() {
        for (float speed : new float[]{0.5F, 1F, 1.5F, 2F, 2.01F}) {
            var first = TimeScript.afterTicks(0, AnimationScript.EMPTY);
            var second = TimeScript.afterTicks(1, AnimationScript.EMPTY);
            var frames = TimedStorage.listOf(List.of(first, second));
            state.addAnimation("loop", LOOP.create(frames), new AnimationModifier(0, 0, speed), () -> {});
            assertTrue(state.tick());
            assertEquals(0, state.frameTicks());
            assertTrue(state.tick());
            assertSame(second, state.afterKeyframe());
            assertEquals(Math.round(1F / speed), state.getDelayTicks());
            if (speed == 0.5F) assertFalse(state.tick());
            assertTrue(state.tick());
            assertSame(first, state.afterKeyframe());
        }
    }

    @Test
    void resumesLoopAfterHigherPriorityHoldStops() {
        var loop = TimeScript.afterTicks(0, AnimationScript.EMPTY);
        var hold = TimeScript.afterTicks(0, AnimationScript.EMPTY);
        var last = TimeScript.afterTicks(1, AnimationScript.EMPTY);
        var low = LOOP.create(TimedStorage.listOf(List.of(loop, last)));
        var high = HOLD_ON_LAST.create(TimedStorage.listOf(List.of(hold, last)));
        state.addAnimation("loop", low, AnimationModifier.DEFAULT, () -> {});
        assertTrue(state.tick());
        assertSame(loop, state.afterKeyframe());
        state.addAnimation("hold", high, AnimationModifier.builder().priority(1).build(), () -> {});
        assertTrue(state.tick());
        assertSame(hold, state.afterKeyframe());
        assertTrue(state.tick());
        assertFalse(state.tick());
        assertSame(last, state.afterKeyframe());
        assertTrue(state.stopAnimation("hold"));
        assertTrue(state.tick());
        assertSame(loop, state.afterKeyframe());
    }
}
