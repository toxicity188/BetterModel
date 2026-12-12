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
import kr.toxicity.model.api.platform.PlatformLocation;
import kr.toxicity.model.api.util.FunctionUtil;
import kr.toxicity.model.api.util.function.FloatSupplier;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class EntityProperty {
    private static final Cache<UUID, EntityProperty> CACHE = Caffeine.newBuilder()
        .expireAfterAccess(1, TimeUnit.MINUTES)
        .build();

    private final Supplier<PlatformLocation> location;
    final AnimationProperty animation;

    private EntityProperty(@NotNull BaseEntity entity) {
        location = FunctionUtil.throttleTick(entity::location);
        animation = new AnimationProperty(entity);
    }

    static @NotNull EntityProperty of(@NotNull BaseEntity entity) {
        var uuid = entity.uuid();
        var cached = CACHE.getIfPresent(uuid);
        if (cached != null) return cached;
        return CACHE.asMap().compute(uuid, (_, current) -> current != null ? current : new EntityProperty(entity));
    }

    @NotNull PlatformLocation location() {
        return location.get();
    }

    static final class AnimationProperty {
        private final FloatSupplier walkSpeed;
        private final BooleanSupplier onWalk;
        private final BooleanSupplier onFly;

        private AnimationProperty(@NotNull BaseEntity entity) {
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
