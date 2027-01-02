/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.mod.platform;

import com.mojang.authlib.GameProfile;
import kr.toxicity.model.api.mod.BetterModelMod;
import kr.toxicity.model.api.platform.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Provides an adapter for converting Mod/NMS objects to BetterModel platform objects.
 * <p>
 * This class implements {@link PlatformAdapter} and offers static utility methods for adapting
 * entities, players, items, and worlds.
 * </p>
 * <pre>{@code
 * PlatformPlayer platformPlayer = ModAdapter.adapt(serverPlayer);
 * }</pre>
 *
 * @since 2.0.0
 */
public final class ModAdapter implements PlatformAdapter {
    /**
     * Creates the adapter used to access platform services.
     */
    public ModAdapter() {
    }

    /**
     * Adapts an NMS entity to a {@link PlatformEntity}.
     *
     * @param entity the NMS entity
     * @return the platform entity
     * @since 2.0.0
     */
    @Contract(value = "_ -> new", pure = true)
    public static PlatformEntity adapt(Entity entity) {
        return ModEntity.of(entity);
    }

    /**
     * Adapts an NMS living entity to a {@link PlatformLivingEntity}.
     *
     * @param livingEntity the NMS living entity
     * @return the platform living entity
     * @since 2.0.0
     */
    @Contract(value = "_ -> new", pure = true)
    public static PlatformLivingEntity adapt(LivingEntity livingEntity) {
        return ModLivingEntity.of(livingEntity);
    }

    /**
     * Adapts an NMS player connection to a {@link PlatformPlayer}.
     *
     * @param connection the NMS player connection
     * @return the platform player
     * @since 2.0.0
     */
    @Contract(value = "_ -> new", pure = true)
    public static PlatformPlayer adapt(ServerPlayerConnection connection) {
        return ModPlayer.of(connection);
    }

    /**
     * Wraps the current connection of a connected server player.
     *
     * @param player the NMS server player
     * @return the platform player
     * @since 2.0.0
     */
    @Contract(value = "_ -> new", pure = true)
    public static PlatformPlayer adapt(ServerPlayer player) {
        return adapt(player.connection);
    }

    /**
     * Creates an offline player with an unknown name without looking up a profile.
     *
     * @param uuid the player UUID
     * @return the platform offline player
     * @since 2.0.0
     */
    @Contract(value = "_ -> new", pure = true)
    public static PlatformOfflinePlayer adapt(UUID uuid) {
        return ModOfflinePlayer.of(uuid, null);
    }

    /**
     * Copies the ID and name from a game profile without resolving skin textures.
     *
     * @param profile the game profile
     * @return the platform offline player
     * @since 2.0.0
     */
    @Contract("_ -> new")
    public static PlatformOfflinePlayer adapt(GameProfile profile) {
        return ModOfflinePlayer.of(profile.id(), profile.name());
    }

    /**
     * Wraps the supplied item stack. Changes through the wrapper affect the original stack.
     *
     * @param itemStack the NMS item stack
     * @return the platform item stack
     * @since 2.0.0
     */
    @Contract(value = "_ -> new", pure = true)
    public static PlatformItemStack adapt(ItemStack itemStack) {
        return ModItemStack.of(itemStack);
    }

    /**
     * Adapts an NMS level to a {@link PlatformWorld}.
     *
     * @param world the NMS level
     * @return the platform world
     * @since 2.0.0
     */
    @Contract(value = "_ -> new", pure = true)
    public static PlatformWorld adapt(Level world) {
        return ModWorld.of(world);
    }

    @Override
    public int serverViewDistance() {
        return server().getPlayerList().getViewDistance();
    }

    @Override
    public boolean isTickThread() {
        return server().isSameThread();
    }

    @Override
    public boolean isRegionSafe() {
        return true;
    }

    @Override
    public @Nullable PlatformPlayer player(UUID uuid) {
        var player = server().getPlayerList().getPlayer(uuid);
        return player == null ? null : adapt(player);
    }

    @Override
    public PlatformOfflinePlayer offlinePlayer(UUID uuid) {
        var profile = server().services().profileResolver().fetchById(uuid).orElse(null);
        return profile == null ? adapt(uuid) : adapt(profile);
    }

    @Override
    public PlatformItemStack air() {
        return adapt(ItemStack.EMPTY);
    }

    @Override
    public PlatformLocation zero() {
        return ModLocation.of(null, 0, 0, 0);
    }

    private MinecraftServer server() {
        return BetterModelMod.platform().server();
    }
}
