/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class FunctionUtilTest {
    @Test
    void cachesNullResultsUntilTheNextRefresh() {
        var first = new AtomicBoolean(true);
        var supplier = FunctionUtil.throttleTick(60_000, () -> first.getAndSet(false) ? null : "refreshed");
        var function = FunctionUtil.throttleTick(60_000, (String value) -> value.isEmpty() ? null : value);

        assertNull(supplier.get());
        assertNull(supplier.get());
        assertNull(function.apply(""));
        assertNull(function.apply("refreshed"));
    }

    @Test
    void cacheHitDoesNotWaitForTheSupplierMonitor() throws Exception {
        var value = FunctionUtil.throttleTick(60_000, Object::new);
        var cached = value.get();
        synchronized (value) {
            var read = CompletableFuture.supplyAsync(value);
            assertSame(cached, read.get(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void retriesWithTheNextArgumentAfterAFailedRefresh() {
        var predicate = FunctionUtil.throttleTick((Predicate<String>) value -> {
            if (value.isEmpty()) throw new IllegalArgumentException();
            return value.equals("ready");
        });
        var function = FunctionUtil.throttleTick(60_000, (Function<String, Integer>) Integer::parseInt);

        assertThrows(IllegalArgumentException.class, () -> predicate.test(""));
        assertTrue(predicate.test("ready"));
        assertThrows(NumberFormatException.class, () -> function.apply(""));
        assertEquals(42, function.apply("42"));
        assertEquals(42, function.apply("7"));
    }

    @Test
    void failedRefreshDoesNotPublishAnUninitializedValue() {
        var ready = new AtomicBoolean();
        var value = FunctionUtil.throttleTick(() -> {
            if (!ready.get()) throw new IllegalStateException();
            return "ready";
        });
        var speed = FunctionUtil.throttleTickFloat(() -> {
            if (!ready.get()) throw new IllegalStateException();
            return 2F;
        });
        var walking = FunctionUtil.throttleTickBoolean(() -> {
            if (!ready.get()) throw new IllegalStateException();
            return true;
        });
        assertThrows(IllegalStateException.class, value::get);
        assertThrows(IllegalStateException.class, speed::getAsFloat);
        assertThrows(IllegalStateException.class, walking::getAsBoolean);
        ready.set(true);
        assertEquals("ready", value.get());
        assertEquals(2F, speed.getAsFloat());
        assertTrue(walking.getAsBoolean());
    }
}
