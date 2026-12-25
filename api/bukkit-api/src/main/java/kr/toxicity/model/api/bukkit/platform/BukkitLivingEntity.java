/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.bukkit.platform;

import kr.toxicity.model.api.platform.PlatformLivingEntity;
import kr.toxicity.model.api.platform.PlatformLocation;
import org.bukkit.entity.LivingEntity;

/**
 * Represents a Bukkit living entity wrapped as a {@link PlatformLivingEntity}.
 *
 * @since 2.0.0
 */
public class BukkitLivingEntity extends BukkitEntity implements PlatformLivingEntity {

    /**
     * Creates a new BukkitLivingEntity wrapper.
     *
     * @param source the source Bukkit living entity
     * @since 2.0.0
     */
    public BukkitLivingEntity(LivingEntity source) {
        super(source);
    }

    /**
     * Returns the underlying Bukkit living entity.
     *
     * @return the source living entity
     * @since 2.0.0
     */
    @Override
    public LivingEntity source() {
        return (LivingEntity) super.source();
    }

    @Override
    public PlatformLocation eyeLocation() {
        return BukkitAdapter.adapt(source().getEyeLocation());
    }
}
