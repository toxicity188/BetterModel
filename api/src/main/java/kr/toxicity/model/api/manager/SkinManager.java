/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.manager;

import kr.toxicity.model.api.armor.ArmorItem;
import kr.toxicity.model.api.armor.ArmorItemProvider;
import kr.toxicity.model.api.profile.ModelProfile;
import kr.toxicity.model.api.skin.SkinData;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Manages the retrieval and caching of player skins.
 * <p>
 * This manager handles fetching skin data from various sources (e.g., Mojang, SkinsRestorer)
 * and provides a fallback skin when a profile cannot be resolved.
 * </p>
 *
 * @since 1.15.2
 */
public interface SkinManager extends Manager {
    /**
     * Registers a visual equipment provider. The first non-null answer in registration order wins,
     * including {@link ArmorItem#EMPTY}. Failures are logged and skipped. Unclaimed slots use NMS.
     * Each call creates an independent registration, even for the same provider. Registrations
     * survive pack reloads. Adding or removing a registration invalidates cached answers.
     * If {@link ArmorItemProvider#isEnabled()} returns false or throws an exception at registration
     * or during a cache refresh, that registration ends permanently.
     * <pre>{@code
     * var handle = skins.addArmorProvider((player, slot) ->
     *     slot == EquipmentSlot.HEAD ? hats.get(player.uuid()) : null);
     * handle.unregister();
     * }</pre>
     *
     * @param provider thread-safe equipment lookup
     * @return an idempotent removal handle for this call only, inactive if the provider was disabled
     * @since 3.9.0
     */
    @NotNull ArmorItemProvider.Registration addArmorProvider(@NotNull ArmorItemProvider provider);

    /**
     * Expires the player's cached slot answers before the next item mapping.
     * Otherwise answers can be reused for one Minecraft tick.
     * <pre>{@code
     * skins.invalidateArmor(player.uuid());
     * tracker.update(TrackerUpdateAction.itemMapping());
     * }</pre>
     *
     * @param player player UUID
     * @since 3.9.0
     */
    void invalidateArmor(@NotNull UUID player);

    /**
     * Returns the fallback skin data used when a skin cannot be resolved.
     *
     * @return the fallback skin data
     * @since 1.15.2
     */
    @NotNull SkinData fallback();

    /**
     * Asynchronously completes an uncompleted model profile to retrieve its skin data.
     *
     * @param profile the uncompleted profile
     * @return a future that completes with the skin data
     * @since 1.15.2
     */
    @NotNull CompletableFuture<? extends SkinData> complete(@NotNull ModelProfile.Uncompleted profile);

    /**
     * Removes a specific profile from the skin cache.
     *
     * @param profile the profile to remove
     * @since 1.15.2
     */
    void removeCache(@NotNull ModelProfile profile);
}
