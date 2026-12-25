/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

/**
 * Defines texture groups and their runtime selections for rendered models.
 * <p>
 * A {@link kr.toxicity.model.api.texture.TextureIdentifier TextureIdentifier}
 * of the form {@code namespace:path} names a texture within a group.
 * {@link kr.toxicity.model.api.texture.TextureIndexer TextureIndexer}
 * assigns each non-default group its own
 * custom model data float slot, so a bone can select textures from several groups
 * independently. The generated item model reads these slots through nested
 * {@code range_dispatch} nodes. The selected child model inherits geometry from
 * its {@code parent} and overrides the relevant textures.
 * </p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * var selection = indexer.newModelData();
 * selection.set(TextureIdentifier.of("skin:winter"));
 * selection.set(TextureIdentifier.of("eyes:blue"));
 * var updatedItem = selection.applyAs(itemStack);
 * }</pre>
 *
 * @since 3.9.0
 */
@NotNullByDefault
@NullMarked
package kr.toxicity.model.api.texture;

import org.jetbrains.annotations.NotNullByDefault;
import org.jspecify.annotations.NullMarked;
