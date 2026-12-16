/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.player;

import kr.toxicity.model.api.bone.BoneItemMapper;
import kr.toxicity.model.api.bone.BoneRenderContext;
import kr.toxicity.model.api.nms.Profiled;
import kr.toxicity.model.api.platform.PlatformItemTransform;
import kr.toxicity.model.api.util.TransformedItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Maps each player bone to one fixed item, for example {@code PlayerLimb.HEAD.apply(context, previous)}.
 */
public enum PlayerLimb implements BoneItemMapper {
    /** Head. */
    HEAD,
    /** Right arm. */
    RIGHT_ARM,
    /** Right forearm. */
    RIGHT_FOREARM,
    /** Left arm. */
    LEFT_ARM,
    /** Left forearm. */
    LEFT_FOREARM,
    /** Hip. */
    HIP,
    /** Waist. */
    WAIST,
    /** Chest. */
    CHEST,
    /** Right leg. */
    RIGHT_LEG,
    /** Right foreleg. */
    RIGHT_FORELEG,
    /** Left leg. */
    LEFT_LEG,
    /** Left foreleg. */
    LEFT_FORELEG,
    /** Cape, hidden when disabled or unavailable. */
    CAPE;

    @Override
    public @NotNull PlatformItemTransform transform() {
        return PlatformItemTransform.FIXED;
    }

    @Override
    public @NotNull TransformedItemStack apply(@NotNull BoneRenderContext context, @NotNull TransformedItemStack previous) {
        return context.skin().item(this, context.source() instanceof Profiled player ? player : null);
    }
}
