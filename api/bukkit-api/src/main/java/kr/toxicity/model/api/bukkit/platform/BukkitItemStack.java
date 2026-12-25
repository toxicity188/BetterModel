/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.bukkit.platform;

import kr.toxicity.model.api.platform.PlatformItemStack;
import kr.toxicity.model.api.platform.PlatformNamespace;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

/**
 * Wraps a Bukkit item stack as a {@link PlatformItemStack}. Changes are applied to
 * the supplied stack when Bukkit provides item metadata. Use {@link #clone()} to edit a copy.
 *
 * @param source the source Bukkit item stack
 * @since 2.0.0
 */
public record BukkitItemStack(ItemStack source) implements PlatformItemStack {
    @Override
    public boolean isAir() {
        return source.getType().isAir() || source.getAmount() <= 0;
    }

    @Override
    @Contract("_ -> this")
    public PlatformItemStack enchant(boolean enchant) {
        var meta = source.getItemMeta();
        if (meta == null) return this;
        meta.setEnchantmentGlintOverride(enchant);
        source.setItemMeta(meta);
        return this;
    }

    @Override
    @Contract("_ -> this")
    public PlatformItemStack itemModel(@Nullable PlatformNamespace namespace) {
        var meta = source.getItemMeta();
        if (meta == null) return this;
        meta.setItemModel(namespace == null ? null : new NamespacedKey(namespace.namespace(), namespace.path()));
        source.setItemMeta(meta);
        return this;
    }

    @Override
    @Contract("-> new")
    public PlatformItemStack clone() {
        return BukkitAdapter.adapt(source.clone());
    }
}
