/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.texture;

import kr.toxicity.model.api.util.PackUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Identifies a texture by group and path. For example, {@code skin:winter} selects
 * {@code winter} within {@code skin}. Unqualified names use {@code default}.
 *
 * @param namespace texture group used for selection
 * @param parent owning model name for pack files, or {@code null} for a lookup
 * @param path texture name within the group
 * @since 3.9.0
 */
public record TextureIdentifier(@NotNull String namespace, @Nullable String parent, @NotNull String path) {

    /**
     * Separates the texture group from the path, as in {@code skin:winter}.
     *
     * @since 3.9.0
     */
    public static final String DELIMITER = ":";
    /**
     * Group assigned to unqualified paths such as {@code winter}.
     * Textures in this group are excluded from dynamic selection.
     *
     * @since 3.9.0
     */
    public static final String DEFAULT_NAMESPACE = "default";
    /**
     * Prefix that omits the owning model name from the generated pack name.
     * For example, {@code global_fur} keeps the same pack name across models.
     *
     * @since 3.9.0
     */
    public static final String GLOBAL_TAG = "global_";

    /**
     * Parses a selection such as {@code TextureIdentifier.of("skin:winter")}.
     *
     * @param raw texture path, optionally prefixed with a group and colon
     * @return identifier without an owning model
     * @since 3.9.0
     */
    public static @NotNull TextureIdentifier of(@NotNull String raw) {
        return of(null, raw);
    }

    /**
     * Splits a texture name at its first colon and retains the owner for pack naming.
     *
     * @param parent owning model name, or {@code null} for a lookup
     * @param raw texture name, for example {@code skin:winter}
     * @return identifier with the supplied parent
     * @since 3.9.0
     */
    public static @NotNull TextureIdentifier of(@Nullable String parent, @NotNull String raw) {
        var split = raw.split(DELIMITER, 2);
        return split.length == 1 ? new TextureIdentifier(DEFAULT_NAMESPACE, parent, split[0]) : new TextureIdentifier(split[0], parent, split[1]);
    }

    /**
     * Tests whether this identifier belongs to a dynamic texture group.
     *
     * @return true if the namespace differs from {@code default}
     * @since 3.9.0
     */
    public boolean hasNamespace() {
        return !namespace.equals(DEFAULT_NAMESPACE);
    }

    /**
     * Builds a pack name from the parent and path. Paths beginning with {@code global_}
     * use the path alone. The group name is omitted.
     *
     * @return sanitized pack name
     * @since 3.9.0
     */
    public @NotNull String packName() {
        return PackUtil.toPackName(parent == null || path.startsWith(GLOBAL_TAG) ? path : parent + "_" + path);
    }
}
