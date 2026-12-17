/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.profile;

import kr.toxicity.model.api.platform.PlatformOfflinePlayer;

/**
 * Profile supplier
 */
public interface ModelProfileSupplier {

    /**
     * Supplies profile
     * @param info info
     * @return uncompleted profile
     */
    ModelProfile.Uncompleted supply(ModelProfileInfo info);

    /**
     * Supplies profile by player
     * @param player player
     * @return uncompleted profile
     */
    default ModelProfile.Uncompleted supply(PlatformOfflinePlayer player) {
        return supply(new ModelProfileInfo(player.uuid(), player.name()));
    }
}
