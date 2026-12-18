/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.exception;

/**
 * Thrown when BetterModel cannot prepare a resource pack name or image.
 * <pre>{@code
 * if (result instanceof BetterModelPlatform.ReloadResult.Failure failure
 *     && failure.throwable() instanceof PackGenerationException error) {
 *     logger.warning(error.getMessage());
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
public final class PackGenerationException extends BetterModelException {

    /**
     * Creates an exception with a diagnostic message and the original cause.
     *
     * @param message the failure description
     * @param cause the original failure
     * @since 3.9.0
     */
    public PackGenerationException(String message, Throwable cause) {
        super(message, cause);
    }
}
