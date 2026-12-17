/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.exception;

/**
 * Thrown when a model contains an element type the importer does not support.
 * <pre>{@code
 * try {
 *     asset.toResult();
 * } catch (UnsupportedModelElementException failure) {
 *     logger.warning(failure.getMessage());
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
public final class UnsupportedModelElementException extends BetterModelException {

    /**
     * Creates an exception with a diagnostic message.
     *
     * @param message the failure description
     * @since 3.9.0
     */
    public UnsupportedModelElementException(String message) {
        super(message);
    }
}
