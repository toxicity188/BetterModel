/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.armor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Visual equipment selection. Unqualified IDs use the Minecraft namespace.
 * <pre>{@code
 * var boots = new ArmorItem(0x223344, "example:boots", "minecraft:coast", "minecraft:gold", "example:night");
 * }</pre>
 * @param tint RGB dye override, or null for the equipment default
 * @param type namespaced equipment asset ID
 * @param trim optional trim pattern ID
 * @param palette optional trim material ID, used together with the pattern
 * @param texture optional texture variant ID for this asset and slot
 * @since 3.9.0
 */
public record ArmorItem(
    @Nullable Integer tint,
    @NotNull String type,
    @Nullable String trim,
    @Nullable String palette,
    @Nullable String texture
) {
    /**
     * Explicitly hides a slot and stops provider lookup. The empty asset ID is reserved.
     *
     * @since 3.9.0
     */
    public static final @NotNull ArmorItem EMPTY = new ArmorItem(null, "", null, null);

    /**
     * Uses the default texture.
     *
     * @param tint optional RGB dye
     * @param type equipment asset ID
     * @param trim optional trim pattern ID
     * @param palette optional trim material ID
     * @since 3.9.0
     */
    public ArmorItem(@Nullable Integer tint, @NotNull String type, @Nullable String trim, @Nullable String palette) {
        this(tint, type, trim, palette, null);
    }
}
