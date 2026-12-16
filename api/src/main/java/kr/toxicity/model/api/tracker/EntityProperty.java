/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.tracker;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import kr.toxicity.model.api.entity.BaseEntity;
import kr.toxicity.model.api.platform.PlatformLivingEntity;
import kr.toxicity.model.api.platform.PlatformLocation;
import kr.toxicity.model.api.platform.PlatformPlayer;
import kr.toxicity.model.api.util.EntityUtil;
import kr.toxicity.model.api.util.EntityUtil.Camera;
import kr.toxicity.model.api.util.FunctionUtil;
import kr.toxicity.model.api.util.function.FloatSupplier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Shares per-tick entity samples between trackers and nametags.
 * For example, use {@code EntityProperty.isCustomNameVisible(player, target)}.
 *
 * @since 3.9.0
 */
@ApiStatus.Internal
public final class EntityProperty {
    private static final Cache<UUID, EntityProperty> CACHE = Caffeine.newBuilder()
        .expireAfterAccess(1, TimeUnit.MINUTES)
        .build();

    private final BaseEntity entity;
    private final Supplier<PlatformLocation> location;
    private final Supplier<Camera> camera;
    final AnimationProperty animation;

    private EntityProperty(@NotNull BaseEntity entity) {
        this.entity = entity;
        location = FunctionUtil.throttleTick(entity::location);
        Supplier<PlatformLocation> eyeLocation = entity.platform() instanceof PlatformLivingEntity livingEntity
            ? livingEntity::eyeLocation
            : location;
        camera = FunctionUtil.throttleTick(() -> EntityUtil.sightFilter(eyeLocation.get()));
        animation = new AnimationProperty();
    }

    static @NotNull EntityProperty of(@NotNull BaseEntity entity) {
        return CACHE.get(entity.uuid(), _ -> new EntityProperty(entity));
    }

    @NotNull PlatformLocation location() {
        return location.get();
    }

    boolean canSee(@NotNull PlatformLocation target) {
        return camera.get().test(target);
    }

    /**
     * Checks nametag visibility using the same camera as the viewer's trackers.
     *
     * @param player the viewer
     * @param target the model's base location
     * @return true if the viewer is aiming at a nearby model
     * @since 3.9.0
     */
    public static boolean isCustomNameVisible(@NotNull PlatformPlayer player, @NotNull PlatformLocation target) {
        var property = CACHE.getIfPresent(player.uuid());
        if (property == null) property = of(BaseEntity.of(player));
        return property.camera.get().isCustomNameVisible(target);
    }

    final class AnimationProperty {
        private final FloatSupplier walkSpeed;
        private final BooleanSupplier onWalk;
        private final BooleanSupplier onFly;

        private AnimationProperty() {
            var damageTick = FunctionUtil.throttleTickFloat(entity::damageTick);
            walkSpeed = FunctionUtil.throttleTickFloat(() -> entity.walkSpeed() + (float) Math.sqrt(damageTick.getAsFloat()));
            onWalk = FunctionUtil.throttleTickBoolean(() -> entity.onWalk() || damageTick.getAsFloat() > 0.25);
            onFly = FunctionUtil.throttleTickBoolean(entity::fly);
        }

        float walkSpeed() {
            return walkSpeed.getAsFloat();
        }

        boolean onWalk() {
            return onWalk.getAsBoolean();
        }

        boolean onFly() {
            return onFly.getAsBoolean();
        }
    }
}
