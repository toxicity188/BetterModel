/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.texture;

import lombok.RequiredArgsConstructor;

import java.util.function.Consumer;

/**
 * Operations on a model's texture group selections.
 * For example, call {@code data.update(TextureUpdateCommand.INIT)} to request
 * the initial selection.
 *
 * @see TextureModelData#update(TextureUpdateCommand)
 * @since 3.9.0
 */
@RequiredArgsConstructor
public enum TextureUpdateCommand {
    /**
     * Chooses a random texture index for each group. A group may retain its current index.
     *
     * @since 3.9.0
     */
    SHUFFLE(TextureModelData::shuffle),
    /**
     * Requests the initial texture selection (index zero).
     *
     * @since 3.9.0
     */
    INIT(TextureModelData::init)
    ;

    final Consumer<TextureModelData> consumer;
}
