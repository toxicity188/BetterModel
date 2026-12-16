/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit.nms.v26_R4

import kr.toxicity.model.api.armor.ArmorItem
import kr.toxicity.model.api.armor.PlayerArmor
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.EquipmentSlot
import org.bukkit.craftbukkit.entity.CraftPlayer

internal data class PlayerArmorImpl(
    private val player: CraftPlayer
) : PlayerArmor {

    override fun helmet(): ArmorItem? {
        return player.handle.getItemBySlot(EquipmentSlot.HEAD).toArmorItem()
    }

    override fun leggings(): ArmorItem? {
        return player.handle.getItemBySlot(EquipmentSlot.LEGS).toArmorItem()
    }

    override fun chestplate(): ArmorItem? {
        return player.handle.getItemBySlot(EquipmentSlot.CHEST).toArmorItem()
    }

    override fun boots(): ArmorItem? {
        return player.handle.getItemBySlot(EquipmentSlot.FEET).toArmorItem()
    }

    private fun VanillaItemStack.toArmorItem(): ArmorItem? = get(DataComponents.EQUIPPABLE)?.assetId?.map {
        val trim = get(DataComponents.TRIM)
        ArmorItem(
            get(DataComponents.DYED_COLOR)?.rgb,
            it.identifier().toString(),
            trim?.pattern?.value()?.assetId?.toString(),
            trim?.material?.value()?.paletteId?.let { palette -> "${palette.namespace}:${palette.path.substringAfterLast('/')}" }
        )
    }?.orElse(null)
}
