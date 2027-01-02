/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

/**
 * Provides shared utility helpers used by API contracts and implementations.
 * <p>
 * The item mapping API uses {@link kr.toxicity.model.api.util.TransformedItemStack}.
 * The static utility classes support internal engine operations.
 * </p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * var transformed = TransformedItemStack.of(itemStack);
 * var copy = transformed.copy();
 * }</pre>
 *
 * @since 3.2.0
 */
@NotNullByDefault
@NullMarked
package kr.toxicity.model.api.util;

import org.jetbrains.annotations.NotNullByDefault;
import org.jspecify.annotations.NullMarked;
