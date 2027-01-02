/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.profile;

import org.jetbrains.annotations.Nullable;

import java.net.URI;

/**
 * Textures and arm geometry for a player profile.
 * @param skin the skin URI, or {@code null} when no custom skin is available
 * @param cape the cape URI, or {@code null} if absent
 * @param slim whether to use slim arms
 * @param raw raw textures
 */
public record ModelProfileSkin(
    @Nullable URI skin,
    @Nullable URI cape,
    boolean slim,
    String raw
) {

    /**
     * Empty skin
     */
    public static final ModelProfileSkin EMPTY = new ModelProfileSkin(null, null, false, "");
}
