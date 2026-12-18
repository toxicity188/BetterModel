/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.function;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.ApiStatus;

import java.util.function.BooleanSupplier;

/**
 * Boolean constant supplier
 */
@RequiredArgsConstructor
@ApiStatus.Internal
public enum BooleanConstantSupplier implements BooleanSupplier {
    /**
     * True
     */
    TRUE(true),
    /**
     * False
     */
    FALSE(false)
    ;

    private final boolean value;

    /**
     * Selects a supplier that always returns the requested value.
     *
     * @param value the constant value
     * @return the supplier for that value
     */
    public static BooleanConstantSupplier of(boolean value) {
        return value ? TRUE : FALSE;
    }

    @Override
    public boolean getAsBoolean() {
        return value;
    }
}
