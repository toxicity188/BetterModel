/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.paper

import io.github.toxicity188.ordel.OrdelRegistration
import io.github.toxicity188.ordel.paper.OrdelPaper
import kr.toxicity.model.api.BetterModelPlatform
import kr.toxicity.model.bukkit.BetterModelPlugin
import kr.toxicity.model.bukkit.command.bukkitCommands

@Suppress("UNUSED")
class BetterModelPaper : BetterModelPlugin() {

    override fun registerCommands(): OrdelRegistration =
        OrdelPaper.register(this, OrdelPaper.builder().bukkitCommands())

    override fun jarType(): BetterModelPlatform.JarType {
        return BetterModelPlatform.JarType.PAPER
    }
}
