/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.exception;

/**
 * Thrown when the built-in importer cannot parse the model JSON.
 * <pre>{@code
 * try {
 *     asset.toResult();
 * } catch (ModelParseException failure) {
 *     logger.warning(failure.getMessage());
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
public final class ModelParseException extends BetterModelException {

    /**
     * Creates an exception with a diagnostic message and the original cause.
     *
     * @param message the failure description
     * @param cause the original failure
     * @since 3.9.0
     */
    public ModelParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
