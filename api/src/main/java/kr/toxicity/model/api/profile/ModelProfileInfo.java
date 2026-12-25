/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.profile;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Identifies a player even when the profile name has not been resolved.
 * @param id the player UUID
 * @param name the player name, or {@code null} if unknown
 */
public record ModelProfileInfo(UUID id, @Nullable String name) {

    /**
     * Unknown info
     */
    public static final ModelProfileInfo UNKNOWN = new ModelProfileInfo(
        UUID.fromString("00000000-0000-0000-0000-000000000000"),
        null
    );
}
