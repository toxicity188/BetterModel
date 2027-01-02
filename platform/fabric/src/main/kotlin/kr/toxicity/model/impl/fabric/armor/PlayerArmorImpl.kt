/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.impl.fabric.armor

import kr.toxicity.model.api.armor.ArmorItem
import kr.toxicity.model.api.armor.PlayerArmor
import net.minecraft.core.component.DataComponents
import net.minecraft.server.network.ServerPlayerConnection
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.equipment.trim.ArmorTrim
import kotlin.jvm.optionals.getOrNull

class PlayerArmorImpl(private val connection: ServerPlayerConnection) : PlayerArmor {

    private val player get() = connection.player

    override fun helmet(): ArmorItem? = player.getItemBySlot(EquipmentSlot.HEAD).toArmorItem()

    override fun leggings(): ArmorItem? = player.getItemBySlot(EquipmentSlot.LEGS).toArmorItem()

    override fun chestplate(): ArmorItem? = player.getItemBySlot(EquipmentSlot.CHEST).toArmorItem()

    override fun boots(): ArmorItem? = player.getItemBySlot(EquipmentSlot.FEET).toArmorItem()

    private fun ItemStack.assetIdOrNull() = get(DataComponents.EQUIPPABLE)?.assetId?.getOrNull()

    private fun ItemStack.toArmorItem() = assetIdOrNull()?.let { asset ->
        val trim = get(DataComponents.TRIM)
        ArmorItem(
            get(DataComponents.DYED_COLOR)?.rgb,
            asset.identifier().toString(),
            trim?.getPath(),
            trim?.getPalette()
        )
    }

    private fun ArmorTrim.getPath() = pattern.value().assetId.toString()

    private fun ArmorTrim.getPalette() = material.value().paletteId.let { "${it.namespace}:${it.path.substringAfterLast('/')}" }
}
