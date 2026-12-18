/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import kr.toxicity.model.api.util.function.BooleanConstantSupplier;
import kr.toxicity.model.api.util.function.FloatConstantSupplier;
import kr.toxicity.model.api.util.function.FloatSupplier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Function util
 */
@ApiStatus.Internal
public final class FunctionUtil {
    /**
     * No initializer
     */
    private FunctionUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Returns a supplier that always returns the given value.
     *
     * @param t the value to return, which may be {@code null}
     * @param <T> the supplied type
     * @return the constant supplier
     */
    public static <T extends @Nullable Object> Supplier<T> asSupplier(T t) {
        return () -> t;
    }

    /**
     * Caches the supplier result, including {@code null}, until the next refresh.
     * @param <T> the supplied type, which may be nullable
     * @param supplier the delegate to invoke on refresh
     * @return the supplier throttled to one refresh per Minecraft tick
     */
    public static <T extends @Nullable Object> Supplier<T> throttleTick(Supplier<T> supplier) {
        return throttleTick(MathUtil.MINECRAFT_TICK_MILLS, supplier);
    }

    /**
     * Caches the supplier result, including {@code null}, until the next refresh.
     * @param <T> the supplied type, which may be nullable
     * @param tick the refresh interval in milliseconds
     * @param supplier the delegate to invoke on refresh
     * @return the throttled supplier
     */
    public static <T extends @Nullable Object> Supplier<T> throttleTick(long tick, Supplier<T> supplier) {
        return supplier instanceof TickThrottledSupplier<T> throttledSupplier ? new TickThrottledSupplier<>(tick, throttledSupplier.delegate) : new TickThrottledSupplier<>(tick, supplier);
    }

    /**
     * Throttles this function by tick
     * @param supplier target
     * @return throttled function
     */
    public static FloatSupplier throttleTickFloat(FloatSupplier supplier) {
        return throttleTickFloat(MathUtil.MINECRAFT_TICK_MILLS, supplier);
    }

    /**
     * Throttles this function by tick
     * @param tick tick
     * @param supplier target
     * @return throttled function
     */
    public static FloatSupplier throttleTickFloat(long tick, FloatSupplier supplier) {
        return switch (supplier) {
            case TickThrottledFloatSupplier throttledSupplier -> new TickThrottledFloatSupplier(tick, throttledSupplier.delegate);
            case FloatConstantSupplier constantSupplier -> constantSupplier;
            default -> new TickThrottledFloatSupplier(tick, supplier);
        };
    }

    /**
     * Throttles this function by tick
     * @param supplier target
     * @return throttled function
     */
    public static BooleanSupplier throttleTickBoolean(BooleanSupplier supplier) {
        return switch (supplier) {
            case TickThrottledBooleanSupplier throttledSupplier -> throttledSupplier;
            case BooleanConstantSupplier booleanConstantSupplier -> booleanConstantSupplier;
            default -> new TickThrottledBooleanSupplier(supplier);
        };
    }

    /**
     * Throttles this function by tick
     * @param <T> type
     * @param predicate target
     * @return throttled function
     */
    public static <T extends @Nullable Object> Predicate<T> throttleTick(Predicate<T> predicate) {
        return predicate instanceof TickThrottledPredicate<T> throttledSupplier ? throttledSupplier : new TickThrottledPredicate<>(predicate);
    }

    /**
     * Caches the result, including {@code null}, across calls regardless of their arguments.
     * @param <T> the input type, which may be nullable
     * @param <R> the result type, which may be nullable
     * @param function the delegate to invoke on refresh
     * @return the function throttled to one refresh per Minecraft tick
     */
    public static <T extends @Nullable Object, R extends @Nullable Object> Function<T, R> throttleTick(Function<T, R> function) {
        return throttleTick(MathUtil.MINECRAFT_TICK_MILLS, function);
    }

    /**
     * Caches the result, including {@code null}, across calls regardless of their arguments.
     * @param <T> the input type, which may be nullable
     * @param <R> the result type, which may be nullable
     * @param tick the refresh interval in milliseconds
     * @param function the delegate to invoke on refresh
     * @return the throttled function
     */
    public static <T extends @Nullable Object, R extends @Nullable Object> Function<T, R> throttleTick(long tick, Function<T, R> function) {
        return function instanceof TickThrottledFunction<T, R> throttledFunction ? new TickThrottledFunction<>(tick, throttledFunction.delegate) : new TickThrottledFunction<>(tick, function);
    }

    private abstract static class TickThrottle<T extends @Nullable Object> {
        private final long tick;
        private volatile long time;

        TickThrottle(long tick) {
            this.tick = tick;
            time = -tick - 1;
        }

        final void refreshIfExpired(T input) {
            var previous = time;
            var now = System.currentTimeMillis();
            if (now - previous < tick) return;
            synchronized (this) {
                if (time != previous) return;
                refresh(input);
                // Publish the timestamp only after the cached value is ready.
                time = now;
            }
        }

        abstract void refresh(T input);
    }

    private static final class TickThrottledSupplier<T extends @Nullable Object> extends TickThrottle<@Nullable Void> implements Supplier<T> {
        private final Supplier<T> delegate;
        private volatile @Nullable T cache;

        public TickThrottledSupplier(long tick, Supplier<T> delegate) {
            super(tick);
            this.delegate = delegate;
        }

        @Override
        void refresh(@Nullable Void ignored) {
            cache = delegate.get();
        }

        @Override
        public @Nullable T get() {
            refreshIfExpired(null);
            return cache;
        }
    }

    private static final class TickThrottledFloatSupplier extends TickThrottle<@Nullable Void> implements FloatSupplier {
        private final FloatSupplier delegate;
        private volatile float cache;

        public TickThrottledFloatSupplier(long tick, FloatSupplier delegate) {
            super(tick);
            this.delegate = delegate;
        }

        @Override
        void refresh(@Nullable Void ignored) {
            cache = delegate.getAsFloat();
        }

        @Override
        public float getAsFloat() {
            refreshIfExpired(null);
            return cache;
        }
    }

    private static final class TickThrottledBooleanSupplier extends TickThrottle<@Nullable Void> implements BooleanSupplier {
        private final BooleanSupplier delegate;
        private volatile boolean cache;

        TickThrottledBooleanSupplier(BooleanSupplier delegate) {
            super(MathUtil.MINECRAFT_TICK_MILLS);
            this.delegate = delegate;
        }

        @Override
        void refresh(@Nullable Void ignored) {
            cache = delegate.getAsBoolean();
        }

        @Override
        public boolean getAsBoolean() {
            refreshIfExpired(null);
            return cache;
        }
    }

    private static final class TickThrottledPredicate<T extends @Nullable Object> extends TickThrottle<T> implements Predicate<T> {
        private final Predicate<T> delegate;
        private volatile boolean cache;

        TickThrottledPredicate(Predicate<T> delegate) {
            super(MathUtil.MINECRAFT_TICK_MILLS);
            this.delegate = delegate;
        }

        @Override
        void refresh(T input) {
            cache = delegate.test(input);
        }

        @Override
        public boolean test(T input) {
            refreshIfExpired(input);
            return cache;
        }
    }

    private static final class TickThrottledFunction<T extends @Nullable Object, R extends @Nullable Object> extends TickThrottle<T> implements Function<T, R> {
        private final Function<T, R> delegate;
        private volatile @Nullable R cache;

        TickThrottledFunction(long tick, Function<T, R> delegate) {
            super(tick);
            this.delegate = delegate;
        }

        @Override
        void refresh(T input) {
            cache = delegate.apply(input);
        }

        @Override
        public @Nullable R apply(T input) {
            refreshIfExpired(input);
            return cache;
        }
    }
}
