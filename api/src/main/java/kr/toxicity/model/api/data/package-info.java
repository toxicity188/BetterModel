/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

/**
 * Defines small shared data values used across model contracts.
 * <p>
 * The package contains lightweight vector records and model asset identifiers
 * that can be reused by raw data, blueprint data, rendering, events, and pack
 * generation without introducing platform dependencies.
 * </p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * var pivot = new Float3(0.0F, 1.0F, 0.0F);
 * var uv = new Float2(0.0F, 16.0F);
 * }</pre>
 *
 * @since 3.2.0
 */
@NotNullByDefault
@NullMarked
package kr.toxicity.model.api.data;

import org.jetbrains.annotations.NotNullByDefault;
import org.jspecify.annotations.NullMarked;
