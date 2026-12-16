/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.skin;

import kr.toxicity.model.api.nms.Profiled;
import kr.toxicity.model.api.player.PlayerLimb;
import kr.toxicity.model.api.profile.ModelProfile;
import kr.toxicity.model.api.util.TransformedItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Skin data of player.
 */
public interface SkinData {

    /**
     * Gets model skin
     * @return skin
     */
    @NotNull ModelProfile profile();

    /**
     * Returns one item with the skin and all applicable equipment, or air for a hidden part.
     * <pre>{@code
     * var head = skin.item(PlayerLimb.HEAD, player);
     * }</pre>
     *
     * @param limb player bone
     * @param player equipment and skin settings, or null for a skin without equipment
     * @return the joint item
     * @since 3.9.0
     */
    @NotNull TransformedItemStack item(@NotNull PlayerLimb limb, @Nullable Profiled player);
}
