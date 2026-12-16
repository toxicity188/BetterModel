/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.manager.playermodel

import io.github.toxicity188.playermodel.PlayerModel
import io.github.toxicity188.playermodel.equipment.EquipmentData
import io.github.toxicity188.playermodel.equipment.EquipmentSlot
import io.github.toxicity188.playermodel.model.CompiledParts
import io.github.toxicity188.playermodel.model.ModelData
import io.github.toxicity188.playermodel.pack.ResourceKey
import io.github.toxicity188.playermodel.skin.SkinLayer
import io.github.toxicity188.playermodel.skin.SkinType
import kr.toxicity.model.api.armor.ArmorItem
import kr.toxicity.model.api.player.PlayerLimb
import kr.toxicity.model.api.player.PlayerSkinParts
import java.awt.image.BufferedImage
import java.util.EnumSet
import io.github.toxicity188.playermodel.model.PlayerLimb as ModelLimb

internal data class Equipment(
    val helmet: ArmorItem?,
    val chestplate: ArmorItem?,
    val leggings: ArmorItem?,
    val boots: ArmorItem?
)

internal class EncodedSkin(
    val model: PlayerModel,
    val parts: PlayerSkinParts,
    skin: BufferedImage,
    cape: BufferedImage?,
    slim: Boolean
) {
    private val capeData = if (parts.isCapeEnabled) cape?.let(model::cape) else null
    private val base = model.skin(
        skin,
        if (slim) SkinType.SLIM else SkinType.CLASSIC,
        EnumSet.noneOf(SkinLayer::class.java).apply {
            if (parts.isHatEnabled) add(SkinLayer.HAT)
            if (parts.isJacketEnabled) add(SkinLayer.JACKET)
            if (parts.isLeftSleeveEnabled) add(SkinLayer.LEFT_SLEEVE)
            if (parts.isRightSleeveEnabled) add(SkinLayer.RIGHT_SLEEVE)
            if (parts.isLeftPantsEnabled) add(SkinLayer.LEFT_PANTS)
            if (parts.isRightPantsEnabled) add(SkinLayer.RIGHT_PANTS)
        }
    )
    private var equipment: Equipment? = null
    private var outfit = base

    fun part(limb: PlayerLimb, armor: Equipment?): ModelData? {
        if (limb == PlayerLimb.CAPE) return capeData
        return compose(armor).part(ModelLimb.valueOf(limb.name))
    }

    private fun compose(items: Equipment?): CompiledParts {
        if (items == null) return base
        if (items != equipment) {
            outfit = CompiledParts.compose(
                base,
                model.select(EquipmentSlot.HEAD, items.helmet),
                model.select(EquipmentSlot.CHEST, items.chestplate),
                model.select(EquipmentSlot.LEGS, items.leggings),
                model.select(EquipmentSlot.FEET, items.boots)
            )
            equipment = items
        }
        return outfit
    }
}

internal fun ArmorItem.validateKeys() {
    ResourceKey.parse(type)
    texture?.let(ResourceKey::parse)
    trim?.let(ResourceKey::parse)
    palette?.let(ResourceKey::parse)
}

private fun PlayerModel.select(slot: EquipmentSlot, item: ArmorItem?): CompiledParts {
    if (item == null) return CompiledParts.EMPTY
    val asset = ResourceKey.parse(item.type)
    val pattern = item.trim?.let(ResourceKey::parse)
    val palette = item.palette?.let(ResourceKey::parse)
    val dye = item.tint?.and(0xFFFFFF)
    val texture = item.texture?.let(ResourceKey::parse)?.takeIf { it in textures(asset, slot) }
    val data = if (pattern != null && palette != null && pattern in trims(asset, slot) && palette in trimPalettes()) {
        EquipmentData(slot, asset, dye, pattern, palette, texture)
    } else EquipmentData(slot, asset, dye, null, null, texture)
    return findEquipment(data) ?: CompiledParts.EMPTY
}
