/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.event;

import kr.toxicity.model.api.armor.EquipmentSlot;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * Collects armor inputs synchronously on every reload with player animation and armor enabled.
 * The default source and local files have been selected. Compilation follows event dispatch.
 * Register again on each event. Do not retain the event or use it from another thread.
 * <pre>{@code
 * BetterModel.eventBus().subscribe(application, ArmorAssetsEvent.class, event -> {
 *     event.equipment("example:knight", modelBytes, false);
 *     event.texture("example:knight", EquipmentSlot.HEAD, "example:night", 0, pngBytes, false);
 * });
 * }</pre>
 * IDs preserve namespaces and default to minecraft. Inputs are copied. Duplicate external keys
 * throw {@link IllegalArgumentException} unless overwrite is true. Overwrite replaces an earlier
 * contribution in dispatch order. Listener order is unspecified. Only vanilla files may also
 * replace local or built-in paths. Conflicting compiled slots, bindings and palettes, malformed
 * files and missing references fail compilation and leave the previous snapshot intact.
 * Handle registration exceptions inside the listener to keep the subscription active.
 *
 * @since 3.9.0
 */
public interface ArmorAssetsEvent extends ModelEvent {
    /**
     * Adds a batch of vanilla pack files. Include the equipment JSON and any new layer textures.
     * <pre>{@code
     * event.vanilla(Map.of(
     *     "assets/example/equipment/robe.json", json,
     *     "assets/example/textures/entity/equipment/humanoid/robe.png", png
     * ), false);
     * }</pre>
     *
     * @param files vanilla equipment, texture, trim or palette paths relative to the pack root
     * @param overwrite allow replacing matching paths including built-in and local files
     * @since 3.9.0
     */
    void vanilla(@NotNull Map<String, byte[]> files, boolean overwrite);

    /**
     * Adds a self-contained armor BBModel with embedded textures.
     *
     * @param asset equipment ID
     * @param model BBModel JSON bytes
     * @param overwrite replace an earlier external BBModel with this ID
     * @since 3.9.0
     */
    void equipment(@NotNull String asset, byte @NotNull [] model, boolean overwrite);

    /**
     * Adds a texture variant to an existing asset and slot.
     *
     * @param asset equipment ID
     * @param slot equipment slot
     * @param variant variant ID selected by the armor item
     * @param binding texture index, zero for vanilla
     * @param png texture data matching the binding's UV aspect ratio
     * @param overwrite replace an earlier external variant for this binding
     * @since 3.9.0
     */
    void texture(@NotNull String asset, @NotNull EquipmentSlot slot, @NotNull String variant, int binding, byte @NotNull [] png, boolean overwrite);

    /**
     * Adds a trim pattern to an existing asset and slot.
     *
     * @param asset equipment ID
     * @param slot equipment slot
     * @param pattern trim ID
     * @param binding texture index
     * @param png grayscale mask matching the binding's UV aspect ratio
     * @param overwrite replace an earlier external pattern for this binding
     * @since 3.9.0
     */
    void trimTexture(@NotNull String asset, @NotNull EquipmentSlot slot, @NotNull String pattern, int binding, byte @NotNull [] png, boolean overwrite);

    /**
     * Adds an eight-shade trim material.
     *
     * @param material material ID
     * @param colors eight RGB integers in palette order
     * @param overwrite replace an earlier external material with this ID
     * @since 3.9.0
     */
    void trimPalette(@NotNull String material, @NotNull List<Integer> colors, boolean overwrite);
}
