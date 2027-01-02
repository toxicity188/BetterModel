/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.exception;

/**
 * Thrown when BetterModel cannot initialize the platform or its resources.
 * <pre>{@code
 * if (result instanceof BetterModelPlatform.ReloadResult.Failure failure
 *     && failure.throwable() instanceof BetterModelInitializationException error) {
 *     logger.warning(error.getMessage());
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
public final class BetterModelInitializationException extends BetterModelException {

    /**
     * Creates an exception with a diagnostic message.
     *
     * @param message the failure description
     * @since 3.9.0
     */
    public BetterModelInitializationException(String message) {
        super(message);
    }

    /**
     * Creates an exception with a diagnostic message and the original cause.
     *
     * @param message the failure description
     * @param cause the original failure
     * @since 3.9.0
     */
    public BetterModelInitializationException(String message, Throwable cause) {
        super(message, cause);
    }
}
