/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.impl.fabric.entity

import io.github.toxicity188.entityvisibility.api.EntityVisibility
import kr.toxicity.model.impl.fabric.modId
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity

val VISIBILITY = EntityVisibility.of(modId())

context(visibility: EntityVisibility)
fun Entity.hide(player: ServerPlayer) {
    visibility.hide(player, this)
}

context(visibility: EntityVisibility)
fun Entity.show(player: ServerPlayer) {
    visibility.show(player, this)
}
