/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import kr.toxicity.model.api.platform.PlatformPlayer;
import kr.toxicity.model.api.util.FunctionUtil;
import kr.toxicity.model.api.util.MathUtil;
import kr.toxicity.model.api.util.function.FloatSupplier;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * Controls transitions, playback speed and viewer selection for an animation.
 * <pre>{@code
 * var modifier = AnimationModifier.builder().player(viewer).speed(1.5F).build();
 * tracker.animate("attack", modifier);
 * }</pre>
 *
 * @param predicate playback condition, or {@code null} to allow playback unconditionally
 * @param start the transition into the animation in Minecraft ticks
 * @param end the transition out of the animation in Minecraft ticks
 * @param priority the priority used to order active animations
 * @param type loop mode, or {@code null} to use the animation default
 * @param speed speed supplier, or {@code null} for normal speed
 * @param override override mode, or {@code null} to use the animation setting
 * @param player the target viewer, or {@code null} for shared playback
 */
public record AnimationModifier(
    @Nullable BooleanSupplier predicate,
    int start,
    int end,
    int priority,
    @Nullable AnimationIterator.Type type,
    @Nullable FloatSupplier speed,
    @Nullable Boolean override,
    @Nullable PlatformPlayer player
) {

    /**
     * Default modifier
     */
    public static final AnimationModifier DEFAULT = builder().build();

    /**
     * Default with play once modifier
     */
    public static final AnimationModifier DEFAULT_WITH_PLAY_ONCE = builder().type(AnimationIterator.Type.PLAY_ONCE).build();

    /**
     * Starts with a one-tick transition in, no transition out and priority zero.
     * @return a new modifier builder
     */
    @Contract(value = "-> new", pure = true)
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Copies the playback settings into a new builder. Priority resets to zero.
     * @return a new modifier builder
     */
    @Contract(value = "-> new", pure = true)
    public Builder toBuilder() {
        return builder()
            .predicate(predicate)
            .start(start)
            .end(end)
            .type(type)
            .speed(speed)
            .override(override)
            .player(player);
    }

    /**
     * Builder
     */
    public static final class Builder {
        private @Nullable BooleanSupplier predicate = null;
        private int startTicks = 1;
        private int endTicks = 0;
        private int priority = 0;
        private @Nullable AnimationIterator.Type type = null;
        private @Nullable FloatSupplier speed = null;
        private @Nullable Boolean override = null;
        private @Nullable PlatformPlayer player = null;

        /**
         * Private initializer
         */
        private Builder() {
        }

        /**
         * Sets the predicate of this modifier
         * @param predicate playback condition, or {@code null} to allow playback unconditionally
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder predicate(@Nullable BooleanSupplier predicate) {
            this.predicate = predicate == null ? null : FunctionUtil.throttleTickBoolean(predicate);
            return this;
        }

        /**
         * Sets the lerp-in time of this modifier
         * @param startTicks the transition into the animation in Minecraft ticks
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder start(int startTicks) {
            this.startTicks = startTicks;
            return this;
        }

        /**
         * Sets the lerp-out time of this modifier
         * @param endTicks the transition out of the animation in Minecraft ticks
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder end(int endTicks) {
            this.endTicks = endTicks;
            return this;
        }

        /**
         * Sets the priority of this modifier
         * @param priority the priority used to order active animations
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder priority(int priority) {
            this.priority = priority;
            return this;
        }

        /**
         * Sets the animation type of this modifier
         * @param type loop mode, or {@code null} to use the animation default
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder type(@Nullable AnimationIterator.Type type) {
            this.type = type;
            return this;
        }

        /**
         * Sets the speed modifier of this modifier
         * @param speed speed
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder speed(float speed) {
            this.speed = toSupplier(speed);
            return this;
        }

        /**
         * Sets the speed modifier of this modifier
         * @param speed speed supplier, or {@code null} for normal speed
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder speed(@Nullable FloatSupplier speed) {
            this.speed = speed == null ? null : FunctionUtil.throttleTickFloat(speed);
            return this;
        }

        /**
         * Sets the override flag of this modifier
         * @param override override flag
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder override(@Nullable Boolean override) {
            this.override = override;
            return this;
        }

        /**
         * Limits playback to one viewer. Per-player playback suppresses animation scripts.
         * @param player the viewer, or {@code null} to restore shared playback
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder player(@Nullable PlatformPlayer player) {
            this.player = player;
            return this;
        }

        /**
         * Copies non-null settings and non-negative transition times. Keeps this builder's priority.
         * @param modifier the settings to merge
         * @return this builder
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder mergeNotDefault(AnimationModifier modifier) {
            if (modifier.predicate != null) predicate(modifier.predicate);
            if (modifier.start >= 0) start(modifier.start);
            if (modifier.end >= 0) end(modifier.end);
            if (modifier.type != null) type(modifier.type);
            if (modifier.speed != null) speed(modifier.speed);
            if (modifier.override != null) override(modifier.override);
            if (modifier.player != null) player(modifier.player);
            return this;
        }

        /**
         * Captures the current settings in a new modifier.
         * @return the configured modifier
         */
        @Contract(value = "-> new", pure = true)
        public AnimationModifier build() {
            return new AnimationModifier(
                predicate,
                startTicks,
                endTicks,
                priority,
                type,
                speed,
                override,
                player
            );
        }
    }


    /**
     * Creates modifier
     *
     * @param startTicks the transition into the animation in Minecraft ticks
     * @param endTicks the transition out of the animation in Minecraft ticks
     */
    public AnimationModifier(int startTicks, int endTicks) {
        this(startTicks, endTicks, null, null);
    }

    /**
     * Creates modifier
     *
     * @param startTicks the transition into the animation in Minecraft ticks
     * @param endTicks the transition out of the animation in Minecraft ticks
     * @param speedValue  speed value
     */
    public AnimationModifier(int startTicks, int endTicks, float speedValue) {
        this(startTicks, endTicks, null, FloatSupplier.of(speedValue));
    }

    /**
     * Creates modifier
     *
     * @param startTicks the transition into the animation in Minecraft ticks
     * @param endTicks the transition out of the animation in Minecraft ticks
     * @param supplier  speed supplier
     */
    public AnimationModifier(int startTicks, int endTicks, @Nullable FloatSupplier supplier) {
        this(startTicks, endTicks, null, supplier);
    }

    /**
     * Creates modifier
     *
     * @param startTicks the transition into the animation in Minecraft ticks
     * @param endTicks the transition out of the animation in Minecraft ticks
     * @param type      type
     */
    public AnimationModifier(int startTicks, int endTicks, @Nullable AnimationIterator.Type type) {
        this(startTicks, endTicks, type, null);
    }

    /**
     * Creates modifier
     *
     * @param startTicks the transition into the animation in Minecraft ticks
     * @param endTicks the transition out of the animation in Minecraft ticks
     * @param type type
     * @param speed     speed
     */
    public AnimationModifier(int startTicks, int endTicks, @Nullable AnimationIterator.Type type, @Nullable FloatSupplier speed) {
        this(null, startTicks, endTicks, type, speed);
    }

    /**
     * Creates modifier
     *
     * @param predicate animation predicate
     * @param startTicks the transition into the animation in Minecraft ticks
     * @param endTicks the transition out of the animation in Minecraft ticks
     * @param type type
     * @param speed     speed
     */
    public AnimationModifier(@Nullable BooleanSupplier predicate, int startTicks, int endTicks, @Nullable AnimationIterator.Type type, @Nullable FloatSupplier speed) {
        this(predicate, startTicks, endTicks, 0, type, speed, null, null);
    }

    /**
     * Gets modifier's type or default value
     * @param defaultType default value
     * @return modifier's type or default value
     */
    @Contract(pure = true)
    public AnimationIterator.Type type(AnimationIterator.Type defaultType) {
        return type != null ? type : defaultType;
    }

    /**
     * Evaluates the speed supplier when present.
     * @return the playback multiplier, or {@code 1} when no supplier is set
     */
    public float speedValue() {
        return speed != null ? speed.getAsFloat() : 1F;
    }

    /**
     * Evaluates the playback condition.
     * @return {@code true} if no condition was supplied or the condition passes
     */
    public boolean predicateValue() {
        return predicate == null || predicate.getAsBoolean();
    }

    /**
     * Resolves the override setting for this playback.
     * @param original the override flag from the animation
     * @return the configured flag, or {@code original} when unspecified
     */
    @Contract(pure = true)
    public boolean override(boolean original) {
        return override != null ? override : original;
    }

    private static @Nullable FloatSupplier toSupplier(float speed) {
        return MathUtil.isSimilar(speed, 1F) ? null : FloatSupplier.of(speed);
    }
}
