/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api;

import kr.toxicity.model.api.data.renderer.ModelRenderer;
import kr.toxicity.model.api.entity.BaseEntity;
import kr.toxicity.model.api.exception.BetterModelInitializationException;
import kr.toxicity.model.api.manager.ModelManager;
import kr.toxicity.model.api.manager.PlayerManager;
import kr.toxicity.model.api.nms.NMS;
import kr.toxicity.model.api.nms.PlayerChannelHandler;
import kr.toxicity.model.api.platform.PlatformEntity;
import kr.toxicity.model.api.tracker.EntityTrackerRegistry;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.*;

/**
 * The main entry point for the BetterModel API.
 * <p>
 * This class provides static access to the platform instance, configuration, model managers,
 * NMS handlers, and entity registries. It serves as a service provider for interacting with the BetterModel engine.
 * </p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * // Retrieve a model renderer by name
 * Optional<ModelRenderer> renderer = BetterModel.model("zombie_custom");
 * renderer.ifPresent(r -> {
 *     // Interact with model renderer
 * });
 *
 * // Access entity tracker registry by UUID
 * Optional<EntityTrackerRegistry> registry = BetterModel.registry(entityUuid);
 * }</pre>
 *
 * @since 1.15.2
 */
public final class BetterModel {

    /**
     * Private initializer to prevent instantiation.
     */
    private BetterModel() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * The singleton platform instance.
     */
    private static @Nullable BetterModelPlatform instance;

    /**
     * Returns the platform configuration manager.
     *
     * @return the configuration manager
     * @since 1.15.2
     */
    public static BetterModelConfig config() {
        return platform().config();
    }

    /**
     * Looks up a loaded model without creating a tracker.
     * <pre>{@code
     * BetterModel.model("demon_knight").ifPresent(model -> model.getOrCreate(entity));
     * }</pre>
     *
     * @param name the name of the model
     * @return an optional containing the renderer if found
     * @since 1.15.2
     */
    public static Optional<ModelRenderer> model(String name) {
        return Optional.ofNullable(modelOrNull(name));
    }

    /**
     * Retrieves a model renderer by its name, or null if not found.
     *
     * @param name the name of the model
     * @return the renderer, or null
     * @since 1.15.2
     */
    public static @Nullable ModelRenderer modelOrNull(String name) {
        return platform().manager(ModelManager.class).model(name);
    }

    /**
     * Retrieves a player limb renderer by its name, wrapped in an Optional.
     *
     * @param name the name of the limb model
     * @return an optional containing the renderer if found
     * @since 1.15.2
     */
    public static Optional<ModelRenderer> limb(String name) {
        return Optional.ofNullable(limbOrNull(name));
    }

    /**
     * Retrieves a player limb renderer by its name, or null if not found.
     *
     * @param name the name of the limb model
     * @return the renderer, or null
     * @since 1.15.2
     */
    public static @Nullable ModelRenderer limbOrNull(String name) {
        return platform().manager(ModelManager.class).limb(name);
    }

    /**
     * Retrieves a player channel handler by the player's UUID.
     *
     * @param uuid the player's UUID
     * @return an optional containing the channel handler if found
     * @since 1.15.2
     */
    public static Optional<PlayerChannelHandler> player(UUID uuid) {
        return Optional.ofNullable(platform().manager(PlayerManager.class).player(uuid));
    }

    /**
     * Looks up an active registry by UUID without loading saved model data.
     *
     * @param uuid the entity's UUID
     * @return an optional containing the registry if found
     * @since 1.15.2
     */
    public static Optional<EntityTrackerRegistry> registry(UUID uuid) {
        return Optional.ofNullable(registryOrNull(uuid));
    }

    /**
     * Looks up the registry for a platform entity, loading saved model data if needed.
     *
     * @param entity the platform entity
     * @return an optional containing the registry if found
     * @since 1.15.2
     */
    public static Optional<EntityTrackerRegistry> registry(PlatformEntity entity) {
        return Optional.ofNullable(registryOrNull(entity));
    }

    /**
     * Looks up the registry for a base entity, loading saved model data if needed.
     *
     * @param entity the base entity
     * @return an optional containing the registry if found
     * @since 1.15.2
     */
    public static Optional<EntityTrackerRegistry> registry(BaseEntity entity) {
        return Optional.ofNullable(registryOrNull(entity));
    }

    /**
     * Looks up an active registry by UUID without loading saved model data.
     *
     * @param uuid the entity's UUID
     * @return the registry, or null
     * @since 1.15.2
     */
    public static @Nullable EntityTrackerRegistry registryOrNull(UUID uuid) {
        return EntityTrackerRegistry.registry(uuid);
    }

    /**
     * Looks up the registry for a platform entity, loading saved model data if needed.
     *
     * @param entity the platform entity
     * @return the registry, or null
     * @since 1.15.2
     */
    public static @Nullable EntityTrackerRegistry registryOrNull(PlatformEntity entity) {
        return registryOrNull(nms().adapt(entity));
    }

    /**
     * Looks up the registry for a base entity, loading saved model data if needed.
     *
     * @param entity the base entity
     * @return the registry, or null
     * @since 1.15.2
     */
    public static @Nullable EntityTrackerRegistry registryOrNull(BaseEntity entity) {
        return EntityTrackerRegistry.registry(entity);
    }

    /**
     * Returns a collection of all loaded model renderers.
     *
     * @return an unmodifiable view of the loaded models
     * @since 1.15.2
     */
    public static @UnmodifiableView Collection<ModelRenderer> models() {
        return platform().manager(ModelManager.class).models();
    }

    /**
     * Returns a collection of all loaded player limb renderers.
     *
     * @return an unmodifiable view of the loaded limb models
     * @since 1.15.2
     */
    public static @UnmodifiableView Collection<ModelRenderer> limbs() {
        return platform().manager(ModelManager.class).limbs();
    }

    /**
     * Returns a set of all loaded model names.
     *
     * @return an unmodifiable view of the loaded model names
     * @since 1.15.2
     */
    public static @UnmodifiableView Set<String> modelKeys() {
        return platform().manager(ModelManager.class).modelKeys();
    }

    /**
     * Returns a set of all loaded player limb model names.
     *
     * @return an unmodifiable view of the loaded limb model names
     * @since 1.15.2
     */
    public static @UnmodifiableView Set<String> limbKeys() {
        return platform().manager(ModelManager.class).limbKeys();
    }

    /**
     * Returns the singleton instance of the BetterModel platform.
     *
     * @return the platform instance
     * @throws NullPointerException if the platform has not been initialized
     * @since 2.0.0
     */
    public static BetterModelPlatform platform() {
        return Objects.requireNonNull(instance, "BetterModel hasn't been initialized yet!");
    }

    /**
     * Returns the NMS handler instance.
     *
     * @return the NMS handler
     * @since 1.15.2
     */
    public static NMS nms() {
        return platform().nms();
    }

    /**
     * Returns the event bus.
     *
     * @return the event bus
     * @since 2.0.0
     */
    public static BetterModelEventBus eventBus() {
        return platform().eventBus();
    }

    /**
     * Registers the platform instance.
     * <p>
     * This method is intended for internal use only during platform initialization.
     * </p>
     *
     * @param instance the platform instance
     * @throws BetterModelInitializationException if the same instance is already registered
     * @since 1.15.2
     */
    @ApiStatus.Internal
    public static void register(BetterModelPlatform instance) {
        Objects.requireNonNull(instance, "instance cannot be null.");
        if (BetterModel.instance == instance) throw new BetterModelInitializationException("Duplicated instance.");
        BetterModel.instance = instance;
    }
}
