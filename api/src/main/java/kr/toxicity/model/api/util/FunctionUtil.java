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
import org.jetbrains.annotations.NotNull;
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
        throw new RuntimeException();
    }

    /**
     * Makes constant value as supplier.
     * @param t value
     * @return supplier that returns always the same object.
     * @param <T> supplier
     */
    public static <T> @NotNull Supplier<T> asSupplier(@NotNull T t) {
        return () -> t;
    }

    /**
     * Throttles this function by tick
     * @param <T> type
     * @param supplier target
     * @return throttled function
     */
    public static <T> @NotNull Supplier<T> throttleTick(@NotNull Supplier<T> supplier) {
        return throttleTick(MathUtil.MINECRAFT_TICK_MILLS, supplier);
    }

    /**
     * Throttles this function by tick
     * @param <T> type
     * @param tick tick
     * @param supplier target
     * @return throttled function
     */
    public static <T> @NotNull Supplier<T> throttleTick(long tick, @NotNull Supplier<T> supplier) {
        return supplier instanceof TickThrottledSupplier<T> throttledSupplier ? new TickThrottledSupplier<>(tick, throttledSupplier.delegate) : new TickThrottledSupplier<>(tick, supplier);
    }

    /**
     * Throttles this function by tick
     * @param supplier target
     * @return throttled function
     */
    public static @NotNull FloatSupplier throttleTickFloat(@NotNull FloatSupplier supplier) {
        return throttleTickFloat(MathUtil.MINECRAFT_TICK_MILLS, supplier);
    }

    /**
     * Throttles this function by tick
     * @param tick tick
     * @param supplier target
     * @return throttled function
     */
    public static @NotNull FloatSupplier throttleTickFloat(long tick, @NotNull FloatSupplier supplier) {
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
    public static @NotNull BooleanSupplier throttleTickBoolean(@NotNull BooleanSupplier supplier) {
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
    public static <T> @NotNull Predicate<T> throttleTick(@NotNull Predicate<T> predicate) {
        return predicate instanceof TickThrottledPredicate<T> throttledSupplier ? throttledSupplier : new TickThrottledPredicate<>(predicate);
    }

    /**
     * Throttles this function by tick
     * @param <T> from
     * @param <R> return
     * @param function target
     * @return throttled function
     */
    public static <T, R> @NotNull Function<T, R> throttleTick(@NotNull Function<T, R> function) {
        return throttleTick(MathUtil.MINECRAFT_TICK_MILLS, function);
    }

    /**
     * Throttles this function by tick
     * @param <T> from
     * @param <R> return
     * @param tick tick
     * @param function target
     * @return throttled function
     */
    public static <T, R> @NotNull Function<T, R> throttleTick(long tick, @NotNull Function<T, R> function) {
        return function instanceof TickThrottledFunction<T, R> throttledFunction ? new TickThrottledFunction<>(tick, throttledFunction.delegate) : new TickThrottledFunction<>(tick, function);
    }

    private abstract static class TickThrottle<T> {
        private final long tick;
        private volatile long time;

        TickThrottle(long tick) {
            this.tick = tick;
            time = -tick - 1;
        }

        final void refreshIfExpired(@Nullable T input) {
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

        abstract void refresh(@Nullable T input);
    }

    private static final class TickThrottledSupplier<T> extends TickThrottle<Void> implements Supplier<T> {
        private final Supplier<T> delegate;
        private volatile T cache;

        public TickThrottledSupplier(long tick, @NotNull Supplier<T> delegate) {
            super(tick);
            this.delegate = delegate;
        }

        @Override
        void refresh(@Nullable Void ignored) {
            cache = delegate.get();
        }

        @Override
        public T get() {
            refreshIfExpired(null);
            return cache;
        }
    }

    private static final class TickThrottledFloatSupplier extends TickThrottle<Void> implements FloatSupplier {
        private final FloatSupplier delegate;
        private volatile float cache;

        public TickThrottledFloatSupplier(long tick, @NotNull FloatSupplier delegate) {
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

    private static final class TickThrottledBooleanSupplier extends TickThrottle<Void> implements BooleanSupplier {
        private final @NotNull BooleanSupplier delegate;
        private volatile boolean cache;

        TickThrottledBooleanSupplier(@NotNull BooleanSupplier delegate) {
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

    private static final class TickThrottledPredicate<T> extends TickThrottle<T> implements Predicate<T> {
        private final @NotNull Predicate<T> delegate;
        private volatile boolean cache;

        TickThrottledPredicate(@NotNull Predicate<T> delegate) {
            super(MathUtil.MINECRAFT_TICK_MILLS);
            this.delegate = delegate;
        }

        @Override
        void refresh(@Nullable T input) {
            cache = delegate.test(input);
        }

        @Override
        public boolean test(@Nullable T input) {
            refreshIfExpired(input);
            return cache;
        }
    }

    private static final class TickThrottledFunction<T, R> extends TickThrottle<T> implements Function<T, R> {
        private final @NotNull Function<T, R> delegate;
        private volatile R cache;

        TickThrottledFunction(long tick, @NotNull Function<T, R> delegate) {
            super(tick);
            this.delegate = delegate;
        }

        @Override
        void refresh(@Nullable T input) {
            cache = delegate.apply(input);
        }

        @Override
        public R apply(@Nullable T input) {
            refreshIfExpired(input);
            return cache;
        }
    }
}
