/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.profile;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.manager.PlayerManager;
import kr.toxicity.model.api.manager.ProfileManager;
import kr.toxicity.model.api.platform.PlatformOfflinePlayer;
import kr.toxicity.model.api.platform.PlatformPlayer;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * A player identity and its resolved skin data.
 * <pre>{@code
 * var profile = ModelProfile.of(player);
 * var skin = profile.skin();
 * }</pre>
 */
public interface ModelProfile {

    /**
     * Unknown skin
     */
    ModelProfile UNKNOWN = of(ModelProfileInfo.UNKNOWN);

    /**
     * Creates a profile with empty textures without requesting skin data.
     * @param info the player identity
     * @return profile
     */
    @Contract(value = "_ -> new", pure = true)
    static ModelProfile of(ModelProfileInfo info) {
        return new Simple(info, ModelProfileSkin.EMPTY);
    }

    /**
     * Pairs the supplied identity and textures without a lookup.
     * @param info the player identity
     * @param skin the resolved textures and model type
     * @return profile
     */
    @Contract(value = "_, _ -> new", pure = true)
    static ModelProfile of(ModelProfileInfo info, ModelProfileSkin skin) {
        return new Simple(info, skin);
    }

    /**
     * Reads the connected player's profile, using the platform profile if no channel is registered.
     * @param player player
     * @return model profile
     */
    static ModelProfile of(PlatformPlayer player) {
        var channel = BetterModel.platform().manager(PlayerManager.class).player(player.uuid());
        return channel != null ? channel.base().profile() : BetterModel.nms().profile(player);
    }

    /**
     * Obtains a profile handle from the configured profile supplier.
     * @param offlinePlayer offline player
     * @return a handle whose {@link Uncompleted#complete()} resolves the profile
     */
    static Uncompleted of(PlatformOfflinePlayer offlinePlayer) {
        return BetterModel.platform().manager(ProfileManager.class).supplier().supply(offlinePlayer);
    }

    /**
     * Looks up an offline player by UUID and obtains a profile handle.
     * @param uuid offline player's uuid
     * @return a handle whose {@link Uncompleted#complete()} resolves the profile
     */
    static Uncompleted of(UUID uuid) {
        return of(BetterModel.platform().adapter().offlinePlayer(uuid));
    }

    /**
     * Returns the player identity.
     * @return the UUID and optional player name
     */
    ModelProfileInfo info();

    /**
     * Returns the resolved skin and cape data.
     * @return the textures, which may be {@link ModelProfileSkin#EMPTY}
     */
    ModelProfileSkin skin();


    /**
     * Wraps this profile so that completion returns an already completed future.
     * @return a handle whose {@link Uncompleted#complete()} resolves the profile
     */
    @Contract(value = "-> new", pure = true)
    default Uncompleted asUncompleted() {
        return new Uncompleted() {
            @Override
            public ModelProfileInfo info() {
                return ModelProfile.this.info();
            }

            @Override
            public CompletableFuture<ModelProfile> complete() {
                return CompletableFuture.completedFuture(ModelProfile.this);
            }
        };
    }

    /**
     * Looks up the online player for this profile by UUID.
     * @return the player, or {@code null} if offline
     */
    default @Nullable PlatformPlayer player() {
        return BetterModel.platform().adapter().player(info().id());
    }

    /**
     * Simple profile
     * @param info the player identity
     * @param skin the resolved textures and model type
     */
    record Simple(ModelProfileInfo info, ModelProfileSkin skin) implements ModelProfile {
    }

    /**
     * Uncompleted profile
     */
    interface Uncompleted {

        /**
         * Returns the player identity.
         * @return the UUID and optional player name
         */
        ModelProfileInfo info();

        /**
         * Resolves the profile and its textures.
         * <pre>{@code
         * var skin = profile.complete().thenApply(ModelProfile::skin);
         * }</pre>
         * @return a future that supplies the resolved profile or reports a lookup failure
         */
        CompletableFuture<ModelProfile> complete();

        /**
         * Creates a profile with the known identity and empty textures without waiting for completion.
         * @return profile
         */
        default ModelProfile fallback() {
            return of(info());
        }
    }
}
