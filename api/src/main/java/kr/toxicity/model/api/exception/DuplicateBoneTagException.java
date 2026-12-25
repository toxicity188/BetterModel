/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.exception;

/**
 * Thrown when a bone tag uses an alias that is already registered.
 * <pre>{@code
 * try {
 *     BoneTag.REGISTRY.addTag(tag);
 * } catch (DuplicateBoneTagException failure) {
 *     logger.warning(failure.getMessage());
 * }
 * }</pre>
 *
 * @since 3.9.0
 */
public final class DuplicateBoneTagException extends BetterModelException {

    /**
     * Creates an exception with a diagnostic message.
     *
     * @param message the failure description
     * @since 3.9.0
     */
    public DuplicateBoneTagException(String message) {
        super(message);
    }
}
