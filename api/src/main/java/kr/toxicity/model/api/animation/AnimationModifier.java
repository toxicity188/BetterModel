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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * A modifier of animation.
 * @param predicate predicate
 * @param start the transition into the animation in Minecraft ticks
 * @param end the transition out of the animation in Minecraft ticks
 * @param priority priority
 * @param type animation type
 * @param speed speed modifier
 * @param override override
 * @param player player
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
    @NotNull
    public static final AnimationModifier DEFAULT = builder().build();

    /**
     * Default with play once modifier
     */
    public static final AnimationModifier DEFAULT_WITH_PLAY_ONCE = builder().type(AnimationIterator.Type.PLAY_ONCE).build();

    /**
     * Creates builder
     * @return builder
     */
    public static @NotNull Builder builder() {
        return new Builder();
    }

    /**
     * Makes this modifier as builder
     * @return builder
     */
    public @NotNull Builder toBuilder() {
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
        private BooleanSupplier predicate = null;
        private int startTicks = 1;
        private int endTicks = 0;
        private int priority = 0;
        private AnimationIterator.Type type = null;
        private FloatSupplier speed = null;
        private Boolean override = null;
        private PlatformPlayer player = null;

        /**
         * Private initializer
         */
        private Builder() {
        }

        /**
         * Sets the predicate of this modifier
         * @param predicate predicate
         * @return self
         */
        public @NotNull Builder predicate(@Nullable BooleanSupplier predicate) {
            this.predicate = predicate == null ? null : FunctionUtil.throttleTickBoolean(predicate);
            return this;
        }

        /**
         * Sets the lerp-in time of this modifier
         * @param startTicks the transition into the animation in Minecraft ticks
         * @return self
         */
        public @NotNull Builder start(int startTicks) {
            this.startTicks = startTicks;
            return this;
        }

        /**
         * Sets the lerp-out time of this modifier
         * @param endTicks the transition out of the animation in Minecraft ticks
         * @return self
         */
        public @NotNull Builder end(int endTicks) {
            this.endTicks = endTicks;
            return this;
        }

        /**
         * Sets the priority of this modifier
         * @param priority priority
         * @return self
         */
        public @NotNull Builder priority(int priority) {
            this.priority = priority;
            return this;
        }

        /**
         * Sets the animation type of this modifier
         * @param type animation type
         * @return self
         */
        public @NotNull Builder type(@Nullable AnimationIterator.Type type) {
            this.type = type;
            return this;
        }

        /**
         * Sets the speed modifier of this modifier
         * @param speed speed
         * @return self
         */
        public @NotNull Builder speed(float speed) {
            this.speed = toSupplier(speed);
            return this;
        }

        /**
         * Sets the speed modifier of this modifier
         * @param speed speed modifier
         * @return self
         */
        public @NotNull Builder speed(@Nullable FloatSupplier speed) {
            this.speed = speed == null ? null : FunctionUtil.throttleTickFloat(speed);
            return this;
        }

        /**
         * Sets the override flag of this modifier
         * @param override override flag
         * @return self
         */
        public @NotNull Builder override(@Nullable Boolean override) {
            this.override = override;
            return this;
        }

        /**
         * Sets the target player of this modifier
         * @param player target player
         * @return self
         */
        public @NotNull Builder player(@Nullable PlatformPlayer player) {
            this.player = player;
            return this;
        }

        /**
         * Merges non-default value with other modifier
         * @param modifier modifier
         * @return self
         */
        public @NotNull Builder mergeNotDefault(@NotNull AnimationModifier modifier) {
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
         * Builds animation modifier
         * @return build
         */
        public @NotNull AnimationModifier build() {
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
    public @NotNull AnimationIterator.Type type(@NotNull AnimationIterator.Type defaultType) {
        return type != null ? type : defaultType;
    }

    /**
     * Gets speed value
     * @return speed value
     */
    public float speedValue() {
        return speed != null ? speed.getAsFloat() : 1F;
    }

    /**
     * Gets predicate value
     * @return predicate value
     */
    public boolean predicateValue() {
        return predicate == null || predicate.getAsBoolean();
    }

    /**
     * Gets override
     * @param original original value
     * @return override
     */
    public boolean override(boolean original) {
        return override != null ? override : original;
    }

    private static @Nullable FloatSupplier toSupplier(float speed) {
        return MathUtil.isSimilar(speed, 1F) ? null : FloatSupplier.of(speed);
    }
}
