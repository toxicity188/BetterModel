/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.manager.debug

import io.github.toxicity188.lexel.context.Context
import kr.toxicity.model.command.CommandMessages
import kr.toxicity.model.manager.ReloadPipeline
import kr.toxicity.model.util.componentOf
import kr.toxicity.model.util.emptyComponentOf
import kr.toxicity.model.util.toComponent
import kr.toxicity.model.util.withComma
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.bossbar.BossBar
import net.kyori.adventure.text.format.NamedTextColor

class BossBarIndicator(
    private val audience: Audience
) : ReloadIndicator {

    private var showed = false
    private val bossBar by lazy {
        BossBar.bossBar(
            emptyComponentOf(),
            0F,
            BossBar.Color.GREEN,
            BossBar.Overlay.PROGRESS
        ).apply {
            showed = true
            audience.showBossBar(this)
        }
    }

    override fun status(status: ReloadPipeline.Status) {
        bossBar.run {
            name(title(status))
            progress(status.progress)
        }
    }

    internal fun title(status: ReloadPipeline.Status) = with(status) {
        if (audience is CommandMessages) {
            val context = Context.builder()
                .put("stage", audience.render("reload.bossbar.${stage.name.lowercase()}"))
                .put("target", target?.toComponent() ?: audience.render("reload.bossbar.unknown"))
                .put("current", current.withComma())
                .put("goal", goal.withComma())
                .build()
            audience.render("reload.bossbar.title", context)
        } else componentOf(stage.fallback) {
            append(" [${target ?: "Unknown"}]".toComponent(NamedTextColor.AQUA))
            append(" (${current.withComma()} / ${goal.withComma()})".toComponent(NamedTextColor.YELLOW))
        }
    }

    override fun close() {
        if (showed) audience.hideBossBar(bossBar)
    }
}
