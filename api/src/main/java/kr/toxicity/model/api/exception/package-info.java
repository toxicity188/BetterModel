/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

/**
 * Provides unchecked exceptions for BetterModel operations.
 * Catch a specific failure when recovery depends on its cause.
 * <pre>{@code
 * try {
 *     asset.toResult();
 * } catch (ModelReadException failure) {
 *     logger.warning(failure.getMessage());
 *     throw failure;
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
@NotNullByDefault
@NullMarked
package kr.toxicity.model.api.exception;

import org.jetbrains.annotations.NotNullByDefault;
import org.jspecify.annotations.NullMarked;
