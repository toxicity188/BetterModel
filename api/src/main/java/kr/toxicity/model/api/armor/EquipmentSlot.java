/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.armor;

/**
 * Player armor slots used for asset registration and item lookup.
 * <pre>{@code
 * if (slot == EquipmentSlot.CHEST) return ArmorItem.EMPTY;
 * }</pre>
 *
 * @since 3.9.0
 */
public enum EquipmentSlot {
    /** Helmet. */
    HEAD,
    /** Chestplate or wings. */
    CHEST,
    /** Leggings. */
    LEGS,
    /** Boots. */
    FEET
}
