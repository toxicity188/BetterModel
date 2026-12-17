/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.function;

import org.jetbrains.annotations.Contract;

import java.util.function.Function;

/**
 * Float constant function
 * @param value value
 * @param <T> type
 */
public record FloatConstantFunction<T>(T value) implements FloatFunction<T> {
    @Override
    public T apply(float value) {
        return this.value;
    }

    @Override
    public <R> FloatFunction<R> map(Function<T, R> mapper) {
        return FloatFunction.of(mapper.apply(value));
    }

    @Override
    @Contract("-> this")
    public FloatFunction<T> memoize() {
        return this;
    }
}
