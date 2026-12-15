/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.armor;

import kr.toxicity.model.api.event.ModelEventApplication;
import kr.toxicity.model.api.platform.PlatformPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

/**
 * Supplies visual equipment during player item mapping. Calls can occur off the server thread.
 * Read thread-safe snapshots and avoid blocking or changing registrations inside the callback.
 * <pre>{@code
 * ArmorItemProvider hats = (player, slot) -> slot == EquipmentSlot.HEAD
 *     ? new ArmorItem(null, "example:hat", null, null) : null;
 * var registration = skins.addArmorProvider(hats);
 * }</pre>
 *
 * @since 3.9.0
 */
@FunctionalInterface
public interface ArmorItemProvider {
    /**
     * Limits a provider's lifetime to the supplied condition. Both checks must pass.
     * <pre>{@code
     * skins.addArmorProvider(ArmorItemProvider.of(plugin::isEnabled, hats));
     * }</pre>
     *
     * @param enabled thread-safe lifetime check
     * @param provider equipment lookup to delegate to
     * @return a provider enabled while both the condition and the provider are enabled
     * @since 3.9.0
     */
    static @NotNull ArmorItemProvider of(@NotNull BooleanSupplier enabled, @NotNull ArmorItemProvider provider) {
        return new ArmorItemProvider() {
            @Override
            public boolean isEnabled() {
                return enabled.getAsBoolean() && provider.isEnabled();
            }

            @Override
            public @Nullable ArmorItem provide(@NotNull PlatformPlayer player, @NotNull EquipmentSlot slot) {
                return provider.provide(player, slot);
            }
        };
    }

    /**
     * Uses the same lifetime check as the application's event subscriptions.
     * <pre>{@code
     * skins.addArmorProvider(ArmorItemProvider.ofApplication(owner, hats));
     * }</pre>
     *
     * @param application application that owns the provider
     * @param provider equipment lookup to delegate to
     * @return a provider enabled while both the application and the provider are enabled
     * @since 3.9.0
     */
    static @NotNull ArmorItemProvider ofApplication(
        @NotNull ModelEventApplication application,
        @NotNull ArmorItemProvider provider
    ) {
        return of(application::isEnabled, provider);
    }

    /**
     * Checks the provider's lifetime at registration and when refreshing cached answers.
     * A false result permanently ends the registration.
     *
     * @return true by default
     * @since 3.9.0
     */
    default boolean isEnabled() {
        return true;
    }

    /**
     * Resolves a slot for the actual player, even when a different skin is displayed.
     *
     * @param player player wearing the equipment
     * @param slot requested slot
     * @return an override, {@link ArmorItem#EMPTY} to hide the slot, or null to try the next provider and finally NMS
     * @since 3.9.0
     */
    @Nullable ArmorItem provide(@NotNull PlatformPlayer player, @NotNull EquipmentSlot slot);

    /**
     * Controls one registration, independent of other registrations of the same provider.
     * <pre>{@code
     * var registration = skins.addArmorProvider(hats);
     * registration.unregister();
     * }</pre>
     *
     * @since 3.9.0
     */
    @FunctionalInterface
    interface Registration {
        /**
         * Removes this registration and invalidates cached answers. Repeated calls have no effect.
         *
         * @since 3.9.0
         */
        void unregister();
    }
}
