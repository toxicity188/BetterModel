/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.renderer;

import kr.toxicity.model.api.bone.BoneName;
import kr.toxicity.model.api.bone.RenderedBone;
import kr.toxicity.model.api.data.blueprint.BlueprintAnimation;
import kr.toxicity.model.api.entity.BaseEntity;
import kr.toxicity.model.api.platform.PlatformEntity;
import kr.toxicity.model.api.platform.PlatformLocation;
import kr.toxicity.model.api.profile.ModelProfile;
import kr.toxicity.model.api.texture.TextureIdentifier;
import kr.toxicity.model.api.tracker.DummyTracker;
import kr.toxicity.model.api.tracker.EntityTracker;
import kr.toxicity.model.api.tracker.TrackerModifier;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Creates independent render pipelines and trackers from a loaded model.
 * Use {@code create} to replace a tracker and {@code getOrCreate} to reuse one.
 * <pre>{@code
 * var tracker = renderer.getOrCreate(entity);
 * tracker.animate("idle");
 * }</pre>
 *
 * @param name the model ID used as the tracker key
 * @param type the renderer category
 * @param textures texture identifiers declared by the model, including unqualified textures
 * @param rendererGroups group map (retained by reference)
 * @param animations animations (retained by reference)
 */
public record ModelRenderer(
    String name,
    Type type,
    Set<TextureIdentifier> textures,
    SequencedMap<BoneName, RendererGroup> rendererGroups,
    Map<String, BlueprintAnimation> animations
) {
    /**
     * Searches each group map before descending into its children in encounter order.
     *
     * @param name the bone name to find
     * @return the first matching group, or {@code null} if absent
     */
    public @Nullable RendererGroup groupByTree(BoneName name) {
        return groupByTree0(rendererGroups, name);
    }

    private static @Nullable RendererGroup groupByTree0(Map<BoneName, RendererGroup> map, BoneName name) {
        if (map.isEmpty()) return null;
        var get = map.get(name);
        if (get != null) return get;
        else return map.values()
            .stream()
            .map(g -> groupByTree0(g.getChildren(), name))
            .filter(Objects::nonNull)
            .findFirst()
            .orElse(null);
    }

    /**
     * Visits every root and its descendants in depth-first order.
     *
     * @return a stream in renderer group order
     */
    public Stream<RendererGroup> flatten() {
        return rendererGroups.values().stream().flatMap(RendererGroup::flatten);
    }

    /**
     * Looks up animation metadata without creating a tracker or starting playback.
     * <pre>{@code
     * float seconds = renderer.animation("attack").map(BlueprintAnimation::second).orElse(0F);
     * }</pre>
     *
     * @param name the animation name as stored in the model
     * @return the animation, or an empty optional if the name is unknown
     */
    public Optional<BlueprintAnimation> animation(String name) {
        return Optional.ofNullable(animations().get(name));
    }

    //----- Dummy -----

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @return the new dummy tracker
     */
    @Contract("_ -> new")
    public DummyTracker create(PlatformLocation location) {
        return create(location, TrackerModifier.DEFAULT);
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param modifier settings for the new tracker
     * @return the new dummy tracker
     */
    @Contract("_, _ -> new")
    public DummyTracker create(PlatformLocation location, TrackerModifier modifier) {
        return create(location, modifier, _ -> {
        });
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new dummy tracker
     */
    @Contract("_, _, _ -> new")
    public DummyTracker create(PlatformLocation location, TrackerModifier modifier, Consumer<DummyTracker> preUpdateConsumer) {
        var source = RenderSource.of(location);
        return source.create(
            pipeline(source),
            modifier,
            preUpdateConsumer
        );
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param profile the profile to use for the new tracker's skin
     * @return the new dummy tracker
     */
    @Contract("_, _ -> new")
    public DummyTracker create(PlatformLocation location, ModelProfile profile) {
        return create(location, profile.asUncompleted());
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the new dummy tracker
     */
    @Contract("_, _, _ -> new")
    public DummyTracker create(PlatformLocation location, ModelProfile profile, TrackerModifier modifier) {
        return create(location, profile.asUncompleted(), modifier);
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new dummy tracker
     */
    @Contract("_, _, _, _ -> new")
    public DummyTracker create(PlatformLocation location, ModelProfile profile, TrackerModifier modifier, Consumer<DummyTracker> preUpdateConsumer) {
        return create(location, profile.asUncompleted(), modifier, preUpdateConsumer);
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param profile the profile to use for the new tracker's skin
     * @return the new dummy tracker
     */
    @Contract("_, _ -> new")
    public DummyTracker create(PlatformLocation location, ModelProfile.Uncompleted profile) {
        return create(location, profile, TrackerModifier.DEFAULT);
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the new dummy tracker
     */
    @Contract("_, _, _ -> new")
    public DummyTracker create(PlatformLocation location, ModelProfile.Uncompleted profile, TrackerModifier modifier) {
        return create(location, profile, modifier, _ -> {
        });
    }

    /**
     * Creates a dummy tracker at the given location without attaching it to an entity.
     *
     * @param location the initial model location
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new dummy tracker
     */
    @Contract("_, _, _, _ -> new")
    public DummyTracker create(PlatformLocation location, ModelProfile.Uncompleted profile, TrackerModifier modifier, Consumer<DummyTracker> preUpdateConsumer) {
        var source = RenderSource.of(location, profile);
        return source.create(
            pipeline(source),
            modifier,
            preUpdateConsumer
        );
    }

    //----- Entity -----

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @return the new entity tracker
     */
    @Contract("_ -> new")
    public EntityTracker create(PlatformEntity entity) {
        return create(BaseEntity.of(entity));
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @return the new entity tracker
     */
    @Contract("_, _ -> new")
    public EntityTracker create(PlatformEntity entity, TrackerModifier modifier) {
        return create(BaseEntity.of(entity), modifier);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new entity tracker
     */
    @Contract("_, _, _ -> new")
    public EntityTracker create(PlatformEntity entity, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return create(BaseEntity.of(entity), modifier, preUpdateConsumer);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @return the new entity tracker
     */
    @Contract("_, _ -> new")
    public EntityTracker create(PlatformEntity entity, ModelProfile.Uncompleted profile) {
        return create(BaseEntity.of(entity), profile);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the new entity tracker
     */
    @Contract("_, _, _ -> new")
    public EntityTracker create(PlatformEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier) {
        return create(BaseEntity.of(entity), profile, modifier);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new entity tracker
     */
    @Contract("_, _, _, _ -> new")
    public EntityTracker create(PlatformEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return create(BaseEntity.of(entity), profile, modifier, preUpdateConsumer);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     *
     * @param entity the entity to follow
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity) {
        return getOrCreate(BaseEntity.of(entity));
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, TrackerModifier modifier) {
        return getOrCreate(BaseEntity.of(entity), modifier);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return getOrCreate(BaseEntity.of(entity), modifier, preUpdateConsumer);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, ModelProfile profile) {
        return getOrCreate(entity, profile.asUncompleted());
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, ModelProfile profile, TrackerModifier modifier) {
        return getOrCreate(entity, profile.asUncompleted(), modifier);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, ModelProfile profile, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return getOrCreate(entity, profile.asUncompleted(), modifier, preUpdateConsumer);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, ModelProfile.Uncompleted profile) {
        return getOrCreate(BaseEntity.of(entity), profile);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier) {
        return getOrCreate(BaseEntity.of(entity), profile, modifier);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(PlatformEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return getOrCreate(BaseEntity.of(entity), profile, modifier, preUpdateConsumer);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @return the new entity tracker
     */
    @Contract("_ -> new")
    public EntityTracker create(BaseEntity entity) {
        return create(entity, TrackerModifier.DEFAULT);
    }
    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @return the new entity tracker
     */
    @Contract("_, _ -> new")
    public EntityTracker create(BaseEntity entity, TrackerModifier modifier) {
        return create(entity, modifier, _ -> {
        });
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new entity tracker
     */
    @Contract("_, _, _ -> new")
    public EntityTracker create(BaseEntity entity, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        var source = RenderSource.of(entity);
        return source.create(
            pipeline(source),
            modifier,
            preUpdateConsumer
        );
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @return the new entity tracker
     */
    @Contract("_, _ -> new")
    public EntityTracker create(BaseEntity entity, ModelProfile profile) {
        return create(entity, profile.asUncompleted());
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the new entity tracker
     */
    @Contract("_, _, _ -> new")
    public EntityTracker create(BaseEntity entity, ModelProfile profile, TrackerModifier modifier) {
        return create(entity, profile.asUncompleted(), modifier);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new entity tracker
     */
    @Contract("_, _, _, _ -> new")
    public EntityTracker create(BaseEntity entity, ModelProfile profile, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return create(entity, profile.asUncompleted(), modifier, preUpdateConsumer);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @return the new entity tracker
     */
    @Contract("_, _ -> new")
    public EntityTracker create(BaseEntity entity, ModelProfile.Uncompleted profile) {
        return create(entity, profile, TrackerModifier.DEFAULT);
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the new entity tracker
     */
    @Contract("_, _, _ -> new")
    public EntityTracker create(BaseEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier) {
        return create(entity, profile, modifier, _ -> {
        });
    }

    /**
     * Creates a tracker for the entity and closes any previous tracker with this model ID.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the new entity tracker
     */
    @Contract("_, _, _, _ -> new")
    public EntityTracker create(BaseEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        var source = RenderSource.of(entity, profile);
        return source.create(
            pipeline(source),
            modifier,
            preUpdateConsumer
        );
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     *
     * @param entity the entity to follow
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity) {
        return getOrCreate(entity, TrackerModifier.DEFAULT);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, TrackerModifier modifier) {
        return getOrCreate(entity, modifier, _ -> {
        });
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return RenderSource.of(entity).getOrCreate(
            name(),
            this::pipeline,
            modifier,
            preUpdateConsumer
        );
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, ModelProfile profile) {
        return getOrCreate(entity, profile.asUncompleted());
    }


    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, ModelProfile profile, TrackerModifier modifier) {
        return getOrCreate(entity, profile.asUncompleted(), modifier);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, ModelProfile profile, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return getOrCreate(entity, profile.asUncompleted(), modifier, preUpdateConsumer);
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, ModelProfile.Uncompleted profile) {
        return getOrCreate(entity, profile, TrackerModifier.DEFAULT);
    }


    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier) {
        return getOrCreate(entity, profile, modifier, _ -> {
        });
    }

    /**
     * Returns the tracker registered under this model ID, or creates one if absent.
     * The supplied settings apply only when a tracker is created.
     *
     * @param entity the entity to follow
     * @param profile the profile to use for the new tracker's skin
     * @param modifier settings for the new tracker
     * @param preUpdateConsumer initializer called before the new tracker's first update
     * @return the existing or newly created tracker
     */
    public EntityTracker getOrCreate(BaseEntity entity, ModelProfile.Uncompleted profile, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
        return RenderSource.of(entity, profile).getOrCreate(
            name(),
            this::pipeline,
            modifier,
            preUpdateConsumer
        );
    }

    private RenderPipeline pipeline(RenderSource<?> source) {
        var fallback = source.fallbackContext();
        return new RenderPipeline(
            this,
            source,
            rendererGroups.values().stream().map(value -> value.create(fallback)).toArray(RenderedBone[]::new)
        );
    }

    /**
     * Renderer type
     */
    @RequiredArgsConstructor
    @Getter
    public enum Type {
        /**
         * General
         */
        GENERAL(true),
        /**
         * Player
         */
        PLAYER(false)
        ;
        private final boolean canBeSaved;
    }
}
