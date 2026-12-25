/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.function;

import org.jetbrains.annotations.Contract;

/**
 * Float to float function
 */
@FunctionalInterface
public interface Float2FloatFunction {
    /**
     * Zero
     */
    Float2FloatConstantFunction ZERO = of(0);

    /**
     * None
     */
    Float2FloatFunction NONE = f -> f;

    /**
     * Applies float value
     * @param value value
     * @return applied value
     */
    float applyAsFloat(float value);

    /**
     * Creates constant function by given value
     * @param value value
     * @return constant function
     */
    @Contract(value = "_ -> new", pure = true)
    static Float2FloatConstantFunction of(float value) {
        return new Float2FloatConstantFunction(value);
    }

    /**
     * Composes this function with a function that receives its result.
     *
     * @param function the second function
     * @return a function that applies both operations in sequence
     */
    default Float2FloatFunction andThen(Float2FloatFunction function) {
        return f -> function.applyAsFloat(applyAsFloat(f));
    }
}
