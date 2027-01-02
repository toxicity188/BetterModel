/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.exception;

/**
 * Thrown when BetterModel cannot access a model asset or read its stream.
 * <pre>{@code
 * try {
 *     asset.toResult();
 * } catch (ModelReadException failure) {
 *     logger.warning(failure.getMessage());
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
public final class ModelReadException extends BetterModelException {

    /**
     * Creates an exception with a diagnostic message and the original cause.
     *
     * @param message the failure description
     * @param cause the original failure
     * @since 3.9.0
     */
    public ModelReadException(String message, Throwable cause) {
        super(message, cause);
    }
}
