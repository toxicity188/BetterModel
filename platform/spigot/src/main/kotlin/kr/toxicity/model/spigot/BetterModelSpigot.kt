/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.spigot

import io.github.toxicity188.ordel.OrdelRegistration
import io.github.toxicity188.ordel.bukkit.OrdelBukkit
import kr.toxicity.model.api.BetterModelPlatform
import kr.toxicity.model.bukkit.BetterModelPlugin
import kr.toxicity.model.bukkit.command.bukkitCommands
import kr.toxicity.model.bukkit.util.ADVENTURE_PLATFORM
import kr.toxicity.model.util.toComponent
import kr.toxicity.model.util.warn
import org.bukkit.Bukkit

@Suppress("UNUSED")
class BetterModelSpigot : BetterModelPlugin() {

    override fun onEnable() {
        if (IS_PAPER) {
            warn(
                "You're using Paper, so you have to use Paper jar!".toComponent(),
                "Please download Paper jar from Modrinth! (https://modrinth.com/plugin/bettermodel)".toComponent()
            )
            return Bukkit.getPluginManager().disablePlugin(this)
        }
        super.onEnable()
    }

    override fun registerCommands(): OrdelRegistration =
        OrdelBukkit.register(this, OrdelBukkit.builder(requireNotNull(ADVENTURE_PLATFORM)).bukkitCommands())

    override fun jarType(): BetterModelPlatform.JarType {
        return BetterModelPlatform.JarType.SPIGOT
    }
}
