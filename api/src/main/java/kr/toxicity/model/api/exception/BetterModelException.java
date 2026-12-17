/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.exception;

/**
 * Base class for unchecked failures reported by BetterModel.
 * <pre>{@code
 * try {
 *     asset.toResult();
 * } catch (BetterModelException failure) {
 *     logger.warning(failure.getMessage());
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
public abstract class BetterModelException extends RuntimeException {

    /**
     * Creates an exception with a diagnostic message.
     *
     * @param message the failure description
     * @since 3.9.0
     */
    protected BetterModelException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a diagnostic message and the original cause.
     *
     * @param message the failure description
     * @param cause the original failure
     * @since 3.9.0
     */
    protected BetterModelException(String message, Throwable cause) {
        super(message, cause);
    }
}
