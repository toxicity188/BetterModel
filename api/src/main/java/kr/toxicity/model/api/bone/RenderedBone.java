/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.bone;

import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSortedSets;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.animation.*;
import kr.toxicity.model.api.animation.keyframe.KeyframeRuntimeContext;
import kr.toxicity.model.api.data.blueprint.BlueprintAnimation;
import kr.toxicity.model.api.data.blueprint.BlueprintElement;
import kr.toxicity.model.api.data.blueprint.ModelBoundingBox;
import kr.toxicity.model.api.data.renderer.RenderSource;
import kr.toxicity.model.api.data.renderer.RendererGroup;
import kr.toxicity.model.api.entity.BaseEntity;
import kr.toxicity.model.api.nms.*;
import kr.toxicity.model.api.platform.PlatformLocation;
import kr.toxicity.model.api.platform.PlatformPlayer;
import kr.toxicity.model.api.texture.TextureIdentifier;
import kr.toxicity.model.api.texture.TextureModelData;
import kr.toxicity.model.api.texture.TextureUpdateCommand;
import kr.toxicity.model.api.tracker.ModelRotation;
import kr.toxicity.model.api.util.*;
import kr.toxicity.model.api.util.collection.SingletonSequencedSet;
import kr.toxicity.model.api.util.function.BonePredicate;
import kr.toxicity.model.api.util.function.FloatConstantSupplier;
import kr.toxicity.model.api.util.function.FloatSupplier;
import kr.toxicity.model.api.util.lock.DuplexLock;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.Map;
import java.util.SequencedSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A rendered item-display.
 */
public final class RenderedBone implements BoneEventHandler {

    private static final int INITIAL_TINT_VALUE = 0xFFFFFF;
    private static final Vector3f EMPTY_VECTOR = new Vector3f();
    private static final BonePosition EMPTY_POSITION = new BonePosition(EMPTY_VECTOR, EMPTY_VECTOR, null);

    @Getter
    @NotNull
    final RendererGroup group;
    private final BoneMovement defaultFrame;
    private volatile BoneRenderContext renderContext;
    private final BoneEventDispatcher eventDispatcher = new BoneEventDispatcher();

    @NotNull
    @Getter
    final RenderedBone root;
    @Nullable
    @Getter
    final RenderedBone parent;
    final RenderedBone[] children;

    private volatile SequencedSet<RenderedBone> flattenBones;
    @Getter
    private final boolean dummyBone;
    private final Object itemLock = new Object();

    //Resource
    @Getter
    @Nullable
    private final ModelDisplay display;
    @Getter
    @Nullable
    private HitBox hitBox;
    @Getter
    @Nullable
    private ModelNametag nametag;

    //Item

    private final TextureModelData textureModelData;

    @Getter
    @Setter
    private BoneItemMapper itemMapper;
    private volatile int previousTint = INITIAL_TINT_VALUE, tint = INITIAL_TINT_VALUE;
    private volatile TransformedItemStack itemStack;

    //Animation
    private final BoneStateHandler globalState;
    private final Map<UUID, BoneStateHandler> perPlayerState = new ConcurrentHashMap<>();
    private volatile ModelRotation rotation = ModelRotation.EMPTY;

    private Supplier<Vector3f> defaultPosition = FunctionUtil.asSupplier(EMPTY_VECTOR);
    private FloatSupplier scale = FloatConstantSupplier.ONE;

    private Function<Vector3f, Vector3f> positionModifier = p -> p;
    private Vector3f lastModifiedPosition = new Vector3f();
    private Function<Quaternionf, Quaternionf> localRotModifier = r -> r, globalRotModifier = r -> r;
    private Quaternionf lastModifiedLocalRot = new Quaternionf(), lastModifiedGlobalRot = new Quaternionf();

    /**
     * Creates entity.
     * @param group group
     * @param parent parent entity
     * @param context render context
     * @param movement spawn movement
     * @param childrenMapper creates the child bones after this bone copies its group's texture selections
     */
    @ApiStatus.Internal
    public RenderedBone(
        @NotNull RendererGroup group,
        @Nullable RenderedBone parent,
        @NotNull BoneRenderContext context,
        @NotNull BoneMovement movement,
        @NotNull Function<RenderedBone, RenderedBone[]> childrenMapper
    ) {
        this.group = group;
        this.parent = parent;
        this.renderContext = context;
        this.textureModelData = group.textureModelData().copy();
        itemMapper = group.getItemMapper();
        root = parent != null ? parent.root : this;
        this.itemStack = itemMapper.apply(renderContext, group.getItemStack());
        this.dummyBone = group.getItemStack().isAir() && itemMapper == BoneItemMapper.EMPTY;
        defaultFrame = movement;
        children = childrenMapper.apply(this);
        if (!dummyBone) {
            display = BetterModel.nms().create(context.source().location(), context.source() instanceof RenderSource.Entity ? -4096 : 0, d -> {
                d.display(itemMapper.transform());
                d.invisible(!group.getParent().visibility());
                d.viewRange(EntityUtil.entityModelViewRadius());
                applyItem(d);
            });
        } else display = null;
        globalState = new BoneStateHandler(null, _ -> {});
    }

    /**
     * Registers this bone as an inverse-kinematics locator if its blueprint defines a chain.
     *
     * @param solver the solver that receives the chain
     */
    public void locator(@NotNull BoneIKSolver solver) {
        if (getGroup().getParent() instanceof BlueprintElement.NullObject nullObject) {
            var ikChainConfig = nullObject.config();
            if (ikChainConfig == null) return;
            solver.addLocator(ikChainConfig, this);
        }
    }

    private @NotNull BoneStateHandler state(@Nullable PlatformPlayer player) {
        return state(player != null ? player.uuid() : null);
    }

    @NotNull BoneStateHandler state(@Nullable UUID uuid) {
        return uuid == null ? globalState : perPlayerState.getOrDefault(uuid, globalState);
    }

    private @NotNull BoneStateHandler getOrCreateState(@Nullable PlatformPlayer player) {
        return getOrCreateState(player != null ? player.uuid() : null);
    }

    private @NotNull BoneStateHandler getOrCreateState(@Nullable UUID uuid) {
        return uuid == null ? globalState : perPlayerState.computeIfAbsent(uuid, u -> {
            eventDispatcher.onStateCreated(this, u);
            return new BoneStateHandler(u, targetUUID -> eventDispatcher.onStateRemoved(this, targetUUID));
        });
    }

    /**
     * Returns the animation currently selected for the shared bone state.
     *
     * @return the active animation, or {@code null} if no animation is selected
     */
    public @Nullable RunningAnimation runningAnimation() {
        return globalState.state.runningAnimation();
    }

    @Override
    public @NotNull BoneEventDispatcher eventDispatcher() {
        return eventDispatcher;
    }

    /**
     * Re-evaluates the item mapper for this bone with its current render context.
     *
     * @param predicate selects the bone whose item can be replaced
     * @return whether the update was applied to the display
     */
    public boolean updateItem(@NotNull Predicate<RenderedBone> predicate) {
        return itemStack(predicate, itemMapper.apply(renderContext, itemStack));
    }

    /**
     * Stores a render context and refreshes the mapped item.
     *
     * @param context the context used by the item mapper
     * @return whether the update was applied to the display
     */
    public boolean updateItem(@NotNull BoneRenderContext context) {
        synchronized (this) {
            renderContext = context;
        }
        return updateItem(_ -> true);
    }

    /**
     * Creates hit box.
     * @param entity target entity
     * @param predicate predicate
     * @param listener hit box listener
     * @return success
     */
    public boolean createHitBox(@NotNull BaseEntity entity, @NotNull Predicate<RenderedBone> predicate, @Nullable HitBoxListener listener) {
        if (predicate.test(this)) {
            var previous = hitBox;
            synchronized (this) {
                if (previous != hitBox) return false;
                var h = group.getHitBox();
                if (h == null) h = ModelBoundingBox.MIN;
                var l = eventDispatcher.onCreateHitBox(this, (listener != null ? listener : HitBoxListener.EMPTY).toBuilder()).build();
                if (hitBox != null) hitBox.removeHitBox();
                hitBox = BetterModel.nms().createHitBox(entity, this, h, group.getMountController(), l);
                return hitBox != null;
            }
        }
        return false;
    }

    /**
     * Creates nametag
     * @param predicate predicate
     * @param consumer nametag consumer
     * @return success
     */
    public boolean createNametag(@NotNull Predicate<RenderedBone> predicate, @NotNull Consumer<ModelNametag> consumer) {
        if (nametag == null && predicate.test(this)) {
            synchronized (this) {
                if (nametag != null) return false;
                nametag = BetterModel.nms().createNametag(this, consumer);
            }
            return true;
        }
        return false;
    }

    /**
     * Make item has enchantment or not
     * @param predicate predicate
     * @param enchant should enchant
     * @return success or not
     */
    public boolean enchant(@NotNull Predicate<RenderedBone> predicate, boolean enchant) {
        return itemStack(predicate, itemStack.modify(i -> i.enchant(enchant)));
    }

    /**
     * Sets the scale of this bone
     * @param scale scale
     */
    public void scale(@NotNull FloatSupplier scale) {
        this.scale = scale;
    }

    /**
     * Applies some function at display
     * @param predicate predicate
     * @param consumer consumer
     * @return success or not
     */
    public boolean applyAtDisplay(@NotNull Predicate<RenderedBone> predicate, @NotNull Consumer<ModelDisplay> consumer) {
        if (display != null && predicate.test(this)) {
            consumer.accept(display);
            return true;
        }
        return false;
    }

    /**
     * Records a recognized texture in this bone's selection, then applies the item if
     * the predicate accepts the bone. Other groups retain their selections.
     *
     * @param predicate filter for the displayed item update
     * @param identifier texture to select, for example {@code TextureIdentifier.of("skin:winter")}
     * @return true if the updated item was applied to a display
     * @since 3.9.0
     */
    public boolean setTexture(@NotNull Predicate<RenderedBone> predicate, @NotNull TextureIdentifier identifier) {
        if (!predicate.test(this)) return false;
        return textureModelData.set(identifier) && itemStack(BonePredicate.TRUE, itemStack.modify(textureModelData::applyAs));
    }

    /**
     * Applies a texture command when the filter accepts this bone.
     * For example, {@code bone.updateTexture(BonePredicate.TRUE, TextureUpdateCommand.INIT)}
     * restores the initial selections.
     *
     * @param predicate selects bones to update
     * @param command operation on the bone's texture groups
     * @return true if the resulting item was applied to a display
     * @since 3.9.0
     */
    public boolean updateTexture(@NotNull Predicate<RenderedBone> predicate, @NotNull TextureUpdateCommand command) {
        if (!predicate.test(this)) return false;
        textureModelData.update(command);
        return itemStack(BonePredicate.TRUE, itemStack.modify(textureModelData::applyAs));
    }

    /**
     * Replaces the displayed item when the predicate accepts this bone.
     * @param predicate predicate
     * @param itemStack target item
     * @return success
     */
    public boolean itemStack(@NotNull Predicate<RenderedBone> predicate, @NotNull TransformedItemStack itemStack) {
        if (this.itemStack != itemStack && predicate.test(this)) {
            synchronized (itemLock) {
                if (this.itemStack == itemStack) return false;
                this.itemStack = itemStack;
                if (display != null) display.invisible(itemStack.isAir());
                return applyItem();
            }
        }
        return false;
    }

    /**
     * Adds local rot modifier.
     * @param predicate predicate
     * @param function animation consumer
     * @return whether to success
     */
    public synchronized boolean addLocalRotModifier(@NotNull Predicate<RenderedBone> predicate, @NotNull Function<Quaternionf, Quaternionf> function) {
        if (predicate.test(this)) {
            localRotModifier = localRotModifier.andThen(function);
            return true;
        }
        return false;
    }

    /**
     * Adds global rot modifier.
     * @param predicate predicate
     * @param function animation consumer
     * @return whether to success
     */
    public synchronized boolean addGlobalRotModifier(@NotNull Predicate<RenderedBone> predicate, @NotNull Function<Quaternionf, Quaternionf> function) {
        if (predicate.test(this)) {
            globalRotModifier = globalRotModifier.andThen(function);
            return true;
        }
        return false;
    }

    /**
     * Adds position modifier.
     * @param predicate predicate
     * @param function animation consumer
     * @return whether to success
     */
    public synchronized boolean addPositionModifier(@NotNull Predicate<RenderedBone> predicate, @NotNull Function<Vector3f, Vector3f> function) {
        if (predicate.test(this)) {
            positionModifier = positionModifier.andThen(function);
            return true;
        }
        return false;
    }

    /**
     * Stores the model rotation and updates the display when one exists.
     *
     * @param rotation the model rotation
     * @param bundler receives the display rotation packet
     * @return whether this bone has a display
     */
    public boolean rotate(@NotNull ModelRotation rotation, @NotNull PacketBundler bundler) {
        this.rotation = rotation;
        if (display != null) {
            display.rotate(rotation, bundler);
            return true;
        }
        return false;
    }

    /**
     * Advances the shared animation state by one update.
     *
     * @return whether this is the first update or the animation state advanced
     */
    public boolean tick() {
        return globalState.tick();
    }

    /**
     * Advances an existing viewer-specific animation state.
     *
     * @param uuid the viewer UUID
     * @return whether that state exists and is on its first update or advanced
     */
    public boolean tick(@NotNull UUID uuid) {
        var get = perPlayerState.get(uuid);
        return get != null && get.tick();
    }

    /**
     * Queues changed display metadata, if this bone has a display.
     *
     * @param bundler receives the metadata packet
     */
    public void dirtyUpdate(@NotNull PacketBundler bundler) {
        var d = display;
        if (d != null) d.sendDirtyEntityData(bundler);
    }

    /**
     * Queues the full display metadata with an explicit item visibility flag.
     *
     * @param showItem whether to show the item
     * @param bundler receives the metadata packet
     */
    public void forceUpdate(boolean showItem, @NotNull PacketBundler bundler) {
        var d = display;
        if (d != null) d.sendEntityData(showItem, bundler);
    }

    /**
     * Queues the full display metadata using the current display visibility.
     *
     * @param bundler receives the metadata packet
     */
    public void forceUpdate(@NotNull PacketBundler bundler) {
        var d = display;
        if (d != null) d.sendEntityData(!d.invisible(), bundler);
    }

    /**
     * Queues an animation transform for the chosen state. A viewer without an override uses the shared state.
     *
     * @param context the runtime context for keyframe evaluation
     * @param uuid the viewer UUID, or {@code null} for the shared state
     * @param bundler receives the animation data
     */
    public void sendTransformation(@NotNull KeyframeRuntimeContext context, @Nullable UUID uuid, @NotNull AnimationBundler bundler) {
        state(uuid).sendTransformation(context, bundler);
    }

    /**
     * Queues the last display transformation for a viewer, even when the pose has
     * not changed. If the viewer has no override, the bone uses its shared state.
     * Bones without a display transformer add no packets.
     *
     * <pre>{@code
     * var bundler = pipeline.createBundler();
     * bone.forceTransformation(channel.uuid(), bundler);
     * if (bundler.isNotEmpty()) bundler.send(channel);
     * }</pre>
     *
     * @param uuid the viewer UUID, or {@code null} for the shared state
     * @param bundler receives the transformation packet
     * @see #sendTransformation(KeyframeRuntimeContext, UUID, AnimationBundler)
     * @since 3.9.0
     */
    public void forceTransformation(@Nullable UUID uuid, @NotNull PacketBundler bundler) {
        var d = state(uuid).transformer;
        if (d != null) d.sendTransformation(bundler);
    }

    /**
     * Returns the interpolation duration of the shared animation state.
     *
     * @return the duration in ticks
     */
    public int interpolationDuration() {
        return globalState.interpolationDuration();
    }

    /**
     * Calculates the transformed bone position with zero additional offsets.
     *
     * @return the position relative to the tracker origin
     */
    public @NotNull Vector3f worldPosition() {
        return worldPosition(EMPTY_POSITION);
    }

    /**
     * Calculates the transformed bone position with the given offsets.
     *
     * @param position the offset and animation state selection
     * @return the position relative to the tracker origin
     */
    public @NotNull Vector3f worldPosition(@NotNull BonePosition position) {
        return worldPosition(position, new BoneMovement());
    }

    /**
     * Calculates the transformed bone position using caller-provided scratch storage.
     *
     * @param cache mutable storage overwritten during evaluation
     * @return the position vector backed by {@code cache}
     */
    public @NotNull Vector3f worldPosition(@NotNull BoneMovement cache) {
        return worldPosition(EMPTY_POSITION, cache);
    }

    /**
     * Calculates the transformed bone position with the given offsets and scratch storage.
     *
     * @param position the offset and animation state selection
     * @param cache mutable storage overwritten during evaluation
     * @return the position vector backed by {@code cache}
     */
    public @NotNull Vector3f worldPosition(@NotNull BonePosition position, @NotNull BoneMovement cache) {
        return state(position.state()).worldPosition(position, cache);
    }

    /**
     * Interpolates the Euler rotation of the shared animation state.
     *
     * @return the interpolated rotation
     */
    public @NotNull Vector3f worldRotation() {
        return worldRotation(null);
    }

    /**
     * Interpolates the Euler rotation for a viewer, falling back to the shared state.
     *
     * @param uuid the viewer UUID, or {@code null} for the shared state
     * @return the interpolated rotation
     */
    public @NotNull Vector3f worldRotation(@Nullable UUID uuid) {
        return state(uuid).worldRotation();
    }

    /**
     * Sets the supplier used to obtain the base offset when updating the display transform.
     *
     * @param movement supplies the base offset
     */
    public void defaultPosition(@NotNull Supplier<Vector3f> movement) {
        defaultPosition = movement;
    }

    private @NotNull Vector3f modifiedPosition(boolean preventModifierUpdate) {
        return preventModifierUpdate ? lastModifiedPosition : (lastModifiedPosition = positionModifier.apply(lastModifiedPosition.set(EMPTY_VECTOR)));
    }

    private @NotNull Quaternionf modifiedLocalRot(boolean preventModifierUpdate) {
        return preventModifierUpdate ? lastModifiedLocalRot : (lastModifiedLocalRot = localRotModifier.apply(lastModifiedLocalRot.identity()));
    }

    private @NotNull Quaternionf modifiedGlobalRot(boolean preventModifierUpdate) {
        return preventModifierUpdate ? lastModifiedGlobalRot : (lastModifiedGlobalRot = globalRotModifier.apply(lastModifiedGlobalRot.identity()));
    }

    /**
     * Restores the previous tint if the bone matches the predicate.
     *
     * @param predicate selects eligible bones
     * @return whether a tint change was applied to the display
     */
    public boolean tint(@NotNull Predicate<RenderedBone> predicate) {
        return tint(predicate, previousTint);
    }

    /**
     * Updates the tint when the bone matches and the tint differs from the current value.
     *
     * @param predicate selects eligible bones
     * @param tint the new tint
     * @return whether a tint change was applied to the display
     */
    public boolean tint(@NotNull Predicate<RenderedBone> predicate, int tint) {
        if (this.tint != tint && predicate.test(this)) {
            synchronized (itemLock) {
                if (this.tint == tint) return false;
                this.previousTint = this.tint;
                this.tint = tint;
                return applyItem();
            }
        }
        return false;
    }

    private boolean applyItem() {
        if (display != null) {
            applyItem(display);
            return true;
        }
        return false;
    }

    private void applyItem(@NotNull ModelDisplay targetDisplay) {
        targetDisplay.item(itemStack.isAir() ? itemStack.itemStack() : BetterModel.nms().tint(itemStack.itemStack(), tint));
    }

    /**
     * Queues a teleport for this bone’s display if one exists.
     *
     * @param location the target location
     * @param bundler receives the teleport packet
     */
    public void teleport(@NotNull PlatformLocation location, @NotNull PacketBundler bundler) {
        if (display != null) display.teleport(location, bundler);
    }

    /**
     * Queues the display spawn and the current shared transform when available.
     *
     * @param hide whether to hide the item when spawning the display
     * @param bundler receives the spawn and transformation packets
     */
    public void spawn(boolean hide, @NotNull PacketBundler bundler) {
        if (display != null) display.spawn(!hide && !display.invisible(), bundler);
        var transformer = globalState.transformer;
        if (transformer != null) transformer.sendTransformation(bundler);
    }

    /**
     * Adds an animation to the state selected by the modifier. A missing track can use the animation’s empty track.
     *
     * @param overrideState the inherited override state
     * @param animator the animation to add
     * @param modifier selects the viewer and playback options
     * @param removeTask callback passed to the animation state for removal
     * @return whether an animation track was added
     */
    public boolean addAnimation(@NotNull AnimationOverrideState overrideState, @NotNull BlueprintAnimation animator, @NotNull AnimationModifier modifier, @NotNull Runnable removeTask) {
        var get = animator.animator().get(name());
        if (get == null && modifier.override(animator.override()) && overrideState.shouldSkip()) return false;
        var type = modifier.type(animator.loop());
        var iterator = get != null ? get.iterator(type) : animator.emptyIterator(type);
        getOrCreateState(modifier.player()).state.addAnimation(animator.name(), iterator, modifier, removeTask);
        return true;
    }

    /**
     * Attempts to replace a named animation using the state selected by the modifier.
     *
     * @param overrideState the inherited override state
     * @param target the name of the animation to replace
     * @param animator the replacement animation
     * @param modifier selects the viewer and playback options
     * @return whether the replacement was attempted after applying the override rules
     */
    public boolean replaceAnimation(@NotNull AnimationOverrideState overrideState, @NotNull String target, @NotNull BlueprintAnimation animator, @NotNull AnimationModifier modifier) {
        var get = animator.animator().get(name());
        if (get == null && modifier.override(animator.override()) && overrideState.shouldSkip()) return false;
        var type = modifier.type(animator.loop());
        var iterator = get != null ? get.iterator(type) : animator.emptyIterator(type);
        state(modifier.player()).state.replaceAnimation(target, iterator, modifier);
        return true;
    }

    /**
     * Stops bone's animation
     * @param filter filter
     * @param name animation's name
     * @param player the viewer, or {@code null} for the shared state
     * @return whether the filter matched and the named animation was stopped
     */
    public boolean stopAnimation(@NotNull Predicate<RenderedBone> filter, @NotNull String name, @Nullable PlatformPlayer player) {
        return filter.test(this) && state(player).state.stopAnimation(name);
    }

    /**
     * Queues removal of the display and nametag, if present.
     * @param bundler packet bundler
     */
    public void remove(@NotNull PacketBundler bundler) {
        if (display != null) display.remove(bundler);
        if (nametag != null) nametag.remove(bundler);
    }

    /**
     * Tests whether the parent element is derived from (an instance of) the specified class type.
     *
     * <pre>{@code
     * boolean locator = bone.isDerivedFrom(BlueprintElement.NullObject.class);
     * }</pre>
     *
     * @param elementClass the expected class type
     * @return {@code true} if the parent is an instance of {@code elementClass}; {@code false} otherwise
     * @since 3.6.0
     */
    public boolean isDerivedFrom(@NotNull Class<? extends BlueprintElement> elementClass) {
        return elementClass.isInstance(getGroup().getParent());
    }

    /**
     * Returns the model-space position of this bone’s root group.
     *
     * @return the root group position
     */
    public @NotNull Vector3f rootPosition() {
        return root.group.getPosition();
    }

    /**
     * Streams this bone and its descendants in depth-first order.
     *
     * @return a stream beginning with this bone
     */
    public @NotNull Stream<RenderedBone> flatten() {
        return flattenBones().stream();
    }

    /**
     * Returns this bone and its descendants in depth-first order.
     *
     * @return the cached unmodifiable set, beginning with this bone
     */
    @Unmodifiable
    @NotNull
    public SequencedSet<RenderedBone> flattenBones() {
        SequencedSet<RenderedBone> set;
        if ((set = flattenBones) != null) return set;
        synchronized (this) {
            if ((set = flattenBones) != null) return set;
            return flattenBones = children.length == 0 ? SingletonSequencedSet.of(this) : Stream.concat(
                Stream.of(this),
                Arrays.stream(children).flatMap(RenderedBone::flatten)
            ).collect(Collectors.collectingAndThen(
                Collectors.toCollection(ObjectLinkedOpenHashSet::new),
                ObjectSortedSets::unmodifiable
            ));
        }
    }

    /**
     * Visits this bone and its descendants, deriving the child predicate from each parent result.
     *
     * @param predicate the initial predicate
     * @param mapper evaluates each bone with its inherited predicate
     * @return whether any evaluation returned {@code true}
     */
    public boolean matchTree(@NotNull BonePredicate predicate, @NotNull BiPredicate<RenderedBone, BonePredicate> mapper) {
        var parentResult = mapper.test(this, predicate);
        var childPredicate = predicate.children(parentResult);
        for (RenderedBone value : children) {
            if (value.matchTree(childPredicate, mapper)) parentResult = true;
        }
        return parentResult;
    }

    /**
     * Visits the animation tree and passes a matched state to descendants of a matching bone.
     *
     * @param overrideState the initial override state
     * @param mapper evaluates each bone with its inherited override state
     * @return whether any evaluation returned {@code true}
     */
    public boolean matchAnimation(@NotNull AnimationOverrideState overrideState, @NotNull BiPredicate<RenderedBone, AnimationOverrideState> mapper) {
        var parentResult = mapper.test(this, overrideState);
        if (parentResult) overrideState = AnimationOverrideState.MATCHED;
        for (RenderedBone value : children) {
            if (value.matchAnimation(overrideState, mapper)) parentResult = true;
        }
        return parentResult;
    }

    /**
     * Calculates the transformed position of the group hitbox offset.
     *
     * @return the hitbox position relative to the tracker origin
     */
    @NotNull
    public Vector3f hitBoxPosition() {
        return hitBoxPosition(new BoneMovement());
    }

    /**
     * Calculates the transformed hitbox position using caller-provided scratch storage.
     *
     * @param cache mutable storage overwritten during evaluation
     * @return the hitbox position vector backed by {@code cache}
     */
    @NotNull
    public Vector3f hitBoxPosition(@NotNull BoneMovement cache) {
        return worldPosition(group.getHitboxPosition(), cache);
    }

    /**
     * Returns the current scale used by the hitbox.
     *
     * @return the scale factor
     */
    public float hitBoxScale() {
        return scale.getAsFloat();
    }

    /**
     * Returns the bone’s current model rotation.
     *
     * @return the model rotation
     */
    @NotNull
    public ModelRotation rotation() {
        return rotation;
    }

    final class BoneStateHandler {

        private final @Nullable UUID uuid;
        private final Consumer<UUID> consumer;

        //States
        private final AnimationStateHandler<AnimationProgress> state;
        private final BoneMovement before = new BoneMovement(), after = new BoneMovement(), current = new BoneMovement();
        private final DisplayTransformer transformer = display != null ? display.createTransformer() : null;

        //Flags
        private boolean firstTick = true;
        private boolean skipInterpolation = false;
        private final AtomicBoolean updateAfter = new AtomicBoolean();
        private final AtomicBoolean updateCurrent = new AtomicBoolean();

        //Caches
        private final Vector3f positionCache = new Vector3f(), scaleCache = new Vector3f();
        private final Quaternionf localRotCache = new Quaternionf(), globalRotCache = new Quaternionf();

        //Lock
        private final DuplexLock lock = new DuplexLock();

        private BoneStateHandler(@Nullable UUID uuid, @NotNull Consumer<UUID> consumer) {
            this.uuid = uuid;
            this.consumer = consumer;
            state = new AnimationStateHandler<>(
                AnimationProgress.EMPTY,
                (_, a) -> skipInterpolation = (a != null && a.skipInterpolation()) || (parent != null && parent.state(uuid).skipInterpolation)
            );
        }

        @NotNull BoneMovement after(@NotNull KeyframeRuntimeContext context) {
            if (!updateAfter.compareAndSet(true, false)) return after;
            var keyframe = state.afterKeyframe(AnimationProgress.EMPTY);
            var preventModifierUpdate = interpolationDuration() < 1;
            var def = keyframe.animate(context, defaultFrame, after);
            if (parent != null) {
                var p = parent.state(uuid).after(context);
                MathUtil.fma(
                        def.position().rotate(p.rotation()),
                        p.scale(),
                        p.position()
                    ).sub(parent.lastModifiedPosition)
                    .add(modifiedPosition(preventModifierUpdate));
                def.scale().mul(p.scale());
                def.rotation().set(parent.lastModifiedGlobalRot.invert(globalRotCache)
                    .mul(modifiedGlobalRot(preventModifierUpdate))
                    .mul((keyframe.globalRotation() ? localRotCache.identity() : p.rotation().div(parent.lastModifiedLocalRot, localRotCache)).mul(def.rotation()))
                    .mul(modifiedLocalRot(preventModifierUpdate))
                );
            } else {
                def.position().add(modifiedPosition(preventModifierUpdate));
                def.rotation().set(modifiedGlobalRot(preventModifierUpdate).get(globalRotCache)
                    .mul(def.rotation())
                    .mul(modifiedLocalRot(preventModifierUpdate)));
            }
            return def;
        }

        private boolean tick() {
            var result = state.tick(() -> {
                if (uuid != null) {
                    perPlayerState.remove(uuid);
                    consumer.accept(uuid);
                }
            }) || firstTick;
            if (result && updateAfter.compareAndSet(false, true)) {
                lock.accessToWriteLock(() -> before.set(current));
                updateCurrent.set(true);
            }
            firstTick = false;
            return result;
        }

        private float progress() {
            return 1F - state.progress();
        }

        /**
         * Returns the duration sent to the item display.
         *
         * @return the duration in whole Minecraft ticks, or zero when interpolation is skipped
         */
        private int interpolationDuration() {
            if (skipInterpolation) return 0;
            var frame = state.frame();
            return Math.round(frame + MathUtil.FLOAT_COMPARISON_EPSILON);
        }

        private void sendTransformation(@NotNull KeyframeRuntimeContext context, @NotNull AnimationBundler bundler) {
            if (!updateCurrent.compareAndSet(true, false)) return;
            var after = after(context);
            var movement = lock.accessToWriteLock(() -> current.set(after));
            if (transformer == null) return;
            var mul = scale.getAsFloat();
            transformer.transform(
                interpolationDuration(),
                MathUtil.fma(
                    itemStack.offset().rotate(movement.rotation(), positionCache)
                        .add(movement.position())
                        .add(root.group.getPosition()),
                    mul,
                    itemStack.position()
                ).add(defaultPosition.get()),
                movement.scale()
                    .mul(itemStack.scale(), scaleCache)
                    .mul(mul)
                    .max(EMPTY_VECTOR),
                movement.rotation(),
                bundler
            );
        }

        private @NotNull Vector3f worldPosition(@NotNull BonePosition position, @NotNull BoneMovement cache) {
            var progress = progress();
            var interpolated = lock.accessToReadLock(() -> updateCurrent.get() ? cache.set(current) : before.lerp(current, progress, cache));
            return MathUtil.fma(
                    interpolated.position()
                        .add(itemStack.offset())
                        .add(position.localOffset())
                        .rotate(interpolated.rotation()),
                    interpolated.scale(),
                    position.globalOffset()
                )
                .add(root.getGroup().getPosition())
                .mul(scale.getAsFloat())
                .rotateX(-rotation.radianX())
                .rotateY(-rotation.radianY());
        }

        private @NotNull Vector3f worldRotation() {
            var progress = progress();
            return lock.accessToReadLock(() -> InterpolationUtil.lerp(before.rawRotation(), current.rawRotation(), progress));
        }
    }

    /**
     * Returns the name and parsed tags of the renderer group.
     *
     * @return the group name
     */
    public @NotNull BoneName name() {
        return getGroup().name();
    }

    /**
     * Returns the UUID of the renderer group.
     *
     * @return the group UUID
     */
    public @NotNull UUID uuid() {
        return getGroup().uuid();
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) return true;
        if (!(obj instanceof RenderedBone bone)) return false;
        return uuid().equals(bone.uuid());
    }

    @Override
    public int hashCode() {
        return uuid().hashCode();
    }

    @Override
    public String toString() {
        return name().toString();
    }
}
