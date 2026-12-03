/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.renderer;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.bone.*;
import kr.toxicity.model.api.data.blueprint.BlueprintElement;
import kr.toxicity.model.api.data.blueprint.ModelBoundingBox;
import kr.toxicity.model.api.mount.MountController;
import kr.toxicity.model.api.mount.MountControllers;
import kr.toxicity.model.api.platform.PlatformItemStack;
import kr.toxicity.model.api.texture.TextureModelData;
import kr.toxicity.model.api.util.MathUtil;
import kr.toxicity.model.api.util.TransformedItemStack;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.joml.Vector3f;

import java.util.SequencedMap;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * A group of models.
 */
@RequiredArgsConstructor
public final class RendererGroup {

    private static final Vector3f DEFAULT_SCALE = new Vector3f(1);
    @Getter
    private final BlueprintElement.Bone parent;

    private final TextureModelData textureModelData;

    @Getter
    private final Vector3f position;
    private final Vector3f rotation;
    private final TransformedItemStack itemStack;
    @Getter
    @Unmodifiable
    private final SequencedMap<BoneName, RendererGroup> children;
    @Getter
    private final @Nullable ModelBoundingBox hitBox;
    @Getter
    private final @NotNull BonePosition hitboxPosition;

    @Getter
    private final @NotNull BoneItemMapper itemMapper;

    @Getter
    private final @NotNull MountController mountController;

    /**
     * Creates group instance.
     * @param textureModelData initial selections applied to the item and copied by each rendered bone
     * @param scale scale
     * @param itemStack item
     * @param group parent
     * @param children children
     * @param box hit-box
     */
    public RendererGroup(
        float scale,
        @NotNull TextureModelData textureModelData,
        @Nullable PlatformItemStack itemStack,
        @NotNull BlueprintElement.Bone group,
        @NotNull SequencedMap<BoneName, RendererGroup> children,
        @Nullable ModelBoundingBox box
    ) {
        this.parent = group;
        this.textureModelData = textureModelData;
        this.children = children;
        this.itemStack = TransformedItemStack.of(
            new Vector3f(),
            new Vector3f(),
            new Vector3f(scale),
            itemStack != null ? textureModelData.applyAs(itemStack) : BetterModel.platform().adapter().air()
        );
        this.itemMapper = name().toItemMapper();
        this.position = group.origin().toBlockScale().toVector();
        this.hitBox = box;
        this.hitboxPosition = new BonePosition(new Vector3f(), box == null ? new Vector3f() : box.centerPoint(), null);
        this.rotation = group.rotation().toVector();
        if (name().tagged(BoneTags.SEAT)) {
            mountController = BetterModel.config().defaultMountController();
        } else if (name().tagged(BoneTags.SUB_SEAT)) {
            mountController = MountControllers.NONE;
        } else mountController = MountControllers.INVALID;
    }

    /**
     * Visits this group followed by its descendants in depth-first order.
     *
     * @return a stream starting with this group
     */
    public @NotNull Stream<RendererGroup> flatten() {
        return children.isEmpty() ? Stream.of(this) : Stream.concat(
            Stream.of(this),
            children.values().stream().flatMap(RendererGroup::flatten)
        );
    }

    /**
     * Gets name
     * @return name
     */
    public @NotNull BoneName name() {
        return parent.name();
    }

    /**
     * Gets uuid
     * @return uuid
     */
    public @NotNull UUID uuid() {
        return parent.uuid();
    }

    /**
     * Creates entity.
     * @param context context
     * @return entity
     */
    public @NotNull RenderedBone create(@NotNull BoneRenderContext context) {
        return create(context, null);
    }

    private @NotNull RenderedBone create(@NotNull BoneRenderContext context, @Nullable RenderedBone parentBone) {
        return new RenderedBone(
            this,
            parentBone,
            context,
            new BoneMovement(
                parentBone != null ? position.sub(parentBone.getGroup().position, new Vector3f()) : new Vector3f(),
                DEFAULT_SCALE,
                MathUtil.toQuaternion(rotation),
                rotation
            ),
            parent -> children.values().stream().map(value -> value.create(context, parent)).toArray(RenderedBone[]::new)
        );
    }

    /**
     * Supplies the initial group selections copied by each rendered bone.
     *
     * @return this group's texture model data
     * @since 3.9.0
     */
    @NotNull
    public TextureModelData textureModelData() {
        return textureModelData;
    }

    /**
     * Gets display item.
     * @return item
     */
    public @NotNull TransformedItemStack getItemStack() {
        return itemStack.copy();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RendererGroup that)) return false;
        return uuid().equals(that.uuid());
    }

    @Override
    public int hashCode() {
        return uuid().hashCode();
    }
}
