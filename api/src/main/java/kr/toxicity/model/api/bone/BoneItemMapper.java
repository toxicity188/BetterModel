/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.bone;

import kr.toxicity.model.api.data.renderer.RenderSource;
import kr.toxicity.model.api.entity.BaseEntity;
import kr.toxicity.model.api.platform.PlatformItemTransform;
import kr.toxicity.model.api.platform.PlatformPlayer;
import kr.toxicity.model.api.util.TransformedItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Item-mapper of bone
 */
public interface BoneItemMapper extends BiFunction<BoneRenderContext, TransformedItemStack, TransformedItemStack> {

    @Override
    TransformedItemStack apply(BoneRenderContext context, TransformedItemStack transformedItemStack);

    /**
     * Empty
     */
    BoneItemMapper EMPTY = new BoneItemMapper() {
        @Override
        public PlatformItemTransform transform() {
            return PlatformItemTransform.FIXED;
        }

        @Override
        public TransformedItemStack apply(BoneRenderContext context, TransformedItemStack transformedItemStack) {
            return transformedItemStack;
        }
    };

    /**
     * Maps the item for a player and keeps the original item for other render sources.
     *
     * @param transform the display transform
     * @param mapper returns the replacement item, or {@code null} to display air
     * @return a mapper that always produces an item
     */
    static BoneItemMapper player(PlatformItemTransform transform, Function<PlatformPlayer, @Nullable TransformedItemStack> mapper) {
        return new BoneItemMapper() {

            private static final TransformedItemStack AIR = TransformedItemStack.empty();

            @Override
            public PlatformItemTransform transform() {
                return transform;
            }

            @Override
            public TransformedItemStack apply(BoneRenderContext context, TransformedItemStack transformedItemStack) {
                if (context.source() instanceof RenderSource.Player player) {
                    var get = mapper.apply(player.entity().platform());
                    return get == null ? AIR : get;
                }
                return transformedItemStack;
            }
        };
    }

    /**
     * Maps the item for an entity and keeps the original item for other render sources.
     *
     * @param transform the display transform
     * @param mapper returns the replacement item, or {@code null} to display air
     * @return a mapper that always produces an item
     */
    static BoneItemMapper entity(PlatformItemTransform transform, Function<BaseEntity, @Nullable TransformedItemStack> mapper) {
        return new BoneItemMapper() {

            private static final TransformedItemStack AIR = TransformedItemStack.empty();

            @Override
            public PlatformItemTransform transform() {
                return transform;
            }

            @Override
            public TransformedItemStack apply(BoneRenderContext context, TransformedItemStack transformedItemStack) {
                if (context.source() instanceof RenderSource.Entity entity) {
                    var get = mapper.apply(entity.entity());
                    return get == null ? AIR : get;
                }
                return transformedItemStack;
            }
        };
    }

    /**
     * Gets this mapper's display is fixed
     * @return fixed
     */
    default boolean fixed() {
        return transform() == PlatformItemTransform.FIXED;
    }

    /**
     * Gets item display transformation
     * @return transformation
     */
    PlatformItemTransform transform();
}
