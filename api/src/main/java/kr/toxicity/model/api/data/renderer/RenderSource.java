/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.renderer;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.armor.PlayerArmor;
import kr.toxicity.model.api.bone.BoneRenderContext;
import kr.toxicity.model.api.entity.BaseEntity;
import kr.toxicity.model.api.entity.BasePlayer;
import kr.toxicity.model.api.manager.SkinManager;
import kr.toxicity.model.api.nms.Profiled;
import kr.toxicity.model.api.platform.PlatformLocation;
import kr.toxicity.model.api.player.PlayerSkinParts;
import kr.toxicity.model.api.profile.ModelProfile;
import kr.toxicity.model.api.tracker.*;
import org.jetbrains.annotations.ApiStatus;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Represents a source for rendering models, providing necessary context such as location and entity data.
 * <p>
 * This interface serves as the entry point for creating {@link Tracker} instances, which manage the lifecycle of a rendered model.
 * It supports both entity-based and location-based (dummy) rendering sources.
 * </p>
 *
 * @param <T> the type of tracker created by this source
 * @since 1.15.2
 */
public sealed interface RenderSource<T extends Tracker> {

    /**
     * Creates a dummy render source at the specified location.
     *
     * @param location the location where the model will be rendered
     * @return a new dummy render source
     * @since 1.15.2
     */
    @ApiStatus.Internal
    static RenderSource.Dummy of(PlatformLocation location) {
        return new DelegatedDummy(location);
    }

    /**
     * Creates a dummy render source at the specified location with a specific model profile.
     *
     * @param location the location where the model will be rendered
     * @param profile the uncompleted model profile to use
     * @return a new profiled dummy render source
     * @since 1.15.2
     */
    @ApiStatus.Internal
    static RenderSource.Dummy of(PlatformLocation location, ModelProfile.Uncompleted profile) {
        return new ProfiledDummy(location, profile);
    }

    /**
     * Creates an entity render source for the given entity with a specific model profile.
     *
     * @param entity the entity to attach the model to
     * @param profile the uncompleted model profile to use
     * @return a new entity render source
     * @since 1.15.2
     */
    @ApiStatus.Internal
    static RenderSource.Entity of(BaseEntity entity, ModelProfile.Uncompleted profile) {
        return entity instanceof BasePlayer player ? new ProfiledPlayer(player, profile) : new ProfiledEntity(entity, profile);
    }

    /**
     * Creates an entity render source for the given entity.
     *
     * @param entity the entity to attach the model to
     * @return a new entity render source
     * @since 1.15.2
     */
    @ApiStatus.Internal
    static RenderSource.Entity of(BaseEntity entity) {
        return entity instanceof BasePlayer player ? new DelegatedPlayer(player) : new DelegatedEntity(entity);
    }

    /**
     * Returns the location of this render source.
     *
     * @return the location
     * @since 1.15.2
     */
    PlatformLocation location();

    /**
     * Creates a new tracker for this render source.
     *
     * @param pipeline the render pipeline to use
     * @param modifier the tracker modifier
     * @param preUpdateConsumer a consumer to run before updates
     * @return the created tracker
     * @since 1.15.2
     */
    T create(RenderPipeline pipeline, TrackerModifier modifier, Consumer<T> preUpdateConsumer);

    /**
     * Asynchronously completes the bone render context for this source.
     * <p>
     * This method may involve fetching skin data or other resources.
     * </p>
     *
     * @return a future completing with the bone render context
     * @since 1.15.2
     */
    CompletableFuture<BoneRenderContext> completeContext();

    /**
     * Returns a fallback bone render context.
     * <p>
     * This context is used when the complete context cannot be resolved or is not yet available.
     * </p>
     *
     * @return the fallback bone render context
     * @since 1.15.2
     */
    default BoneRenderContext fallbackContext() {
        return new BoneRenderContext(this);
    }

    /**
     * Represents a render source attached to an entity.
     *
     * @since 1.15.2
     */
    sealed interface Entity extends RenderSource<EntityTracker> {
        /**
         * Returns the entity associated with this source.
         *
         * @return the entity
         * @since 1.15.2
         */
        BaseEntity entity();

        @Override
        default PlatformLocation location() {
            return entity().location();
        }

        @Override
        default EntityTracker create(RenderPipeline pipeline, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
            return EntityTrackerRegistry.getOrCreate(entity()).create(pipeline.name(), r -> new EntityTracker(r, pipeline, modifier, preUpdateConsumer));
        }

        /**
         * Gets or creates an entity tracker for this source.
         *
         * @param name the name of the tracker
         * @param function a function for the render pipeline
         * @param modifier the tracker modifier
         * @param preUpdateConsumer a consumer to run before updates
         * @return the entity tracker
         * @since 1.15.2
         */
        default EntityTracker getOrCreate(String name, Function<RenderSource.Entity, RenderPipeline> function, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
            return EntityTrackerRegistry.getOrCreate(entity()).getOrCreate(name, r -> new EntityTracker(r, function.apply(this), modifier, preUpdateConsumer));
        }
    }

    /**
     * Represents a render source attached to a player.
     *
     * @since 3.2.0
     */
    sealed interface Player extends Entity, Profiled {
        @Override
        BasePlayer entity();

        @Override
        default EntityTracker create(RenderPipeline pipeline, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
            return EntityTrackerRegistry.getOrCreate(entity()).create(pipeline.name(), r -> new PlayerTracker(r, pipeline, modifier, preUpdateConsumer));
        }

        @Override
        default EntityTracker getOrCreate(String name, Function<Entity, RenderPipeline> function, TrackerModifier modifier, Consumer<EntityTracker> preUpdateConsumer) {
            return EntityTrackerRegistry.getOrCreate(entity()).getOrCreate(name, r -> new PlayerTracker(r, function.apply(this), modifier, preUpdateConsumer));
        }

        @Override
        default ModelProfile profile() {
            return entity().profile();
        }

        @Override
        default PlayerArmor armors() {
            return entity().armors();
        }

        @Override
        default PlayerSkinParts skinParts() {
            return entity().skinParts();
        }
    }

    /**
     * Represents a render source at a fixed location, not attached to an entity.
     *
     * @since 1.15.2
     */
    sealed interface Dummy extends RenderSource<DummyTracker> {
        @Override
        default DummyTracker create(RenderPipeline pipeline, TrackerModifier modifier, Consumer<DummyTracker> preUpdateConsumer) {
            return new DummyTracker(location(), pipeline, modifier, preUpdateConsumer);
        }
    }


    /**
     * A basic implementation of {@link Dummy} with a location.
     *
     * @param location the location
     * @since 1.15.2
     */
    record DelegatedDummy(PlatformLocation location) implements Dummy {
        @Override
        public CompletableFuture<BoneRenderContext> completeContext() {
            return CompletableFuture.completedFuture(fallbackContext());
        }
    }

    /**
     * A profiled implementation of {@link Dummy} with a location and a model profile.
     *
     * @param location the location
     * @param profile the model profile
     * @since 1.15.2
     */
    record ProfiledDummy(PlatformLocation location, ModelProfile.Uncompleted profile) implements Dummy {
        @Override
        public CompletableFuture<BoneRenderContext> completeContext() {
            return BetterModel.platform().manager(SkinManager.class).complete(profile).thenApply(skin -> new BoneRenderContext(this, skin));
        }
    }

    /**
     * A basic implementation of {@link Entity} wrapping a {@link BaseEntity}.
     *
     * @param entity the entity
     * @since 1.15.2
     */
    record DelegatedEntity(BaseEntity entity) implements Entity {

        @Override
        public CompletableFuture<BoneRenderContext> completeContext() {
            return CompletableFuture.completedFuture(fallbackContext());
        }
    }

    /**
     * A profiled implementation of {@link Entity} wrapping a {@link BaseEntity} and a model profile.
     *
     * @param entity the entity
     * @param profile the model profile
     * @since 1.15.2
     */
    record ProfiledEntity(BaseEntity entity, ModelProfile.Uncompleted profile) implements Entity {

        @Override
        public CompletableFuture<BoneRenderContext> completeContext() {
            return BetterModel.platform().manager(SkinManager.class).complete(profile).thenApply(skin -> new BoneRenderContext(this, skin));
        }
    }

    /**
     * A basic implementation of {@link Entity} wrapping a {@link BasePlayer}.
     *
     * @param entity the player entity
     * @since 1.15.2
     */
    record DelegatedPlayer(BasePlayer entity) implements Player {

        @Override
        public CompletableFuture<BoneRenderContext> completeContext() {
            return BetterModel.platform().manager(SkinManager.class).complete(profile().asUncompleted()).thenApply(skin -> new BoneRenderContext(this, skin));
        }
    }

    /**
     * A profiled implementation of {@link Entity} wrapping a {@link BasePlayer} and a model profile.
     *
     * @param entity the player entity
     * @param externalProfile the external model profile
     * @since 1.15.2
     */
    record ProfiledPlayer(BasePlayer entity, ModelProfile.Uncompleted externalProfile) implements Player {

        @Override
        public CompletableFuture<BoneRenderContext> completeContext() {
            return BetterModel.platform().manager(SkinManager.class).complete(externalProfile).thenApply(skin -> new BoneRenderContext(this, skin));
        }
    }
}
