/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import io.github.toxicity188.lexel.context.Context
import io.github.toxicity188.ordel.message.OrdelMessageType
import io.github.toxicity188.updatechecker.UpdateCheckException
import io.github.toxicity188.updatechecker.UpdateChecker
import io.github.toxicity188.updatechecker.VersionType
import kr.toxicity.model.command.CommandMessages
import net.kyori.adventure.text.Component

private const val VERSION_FAILURE = "Unable to get BetterModel's version info."

private object Modrinth {
    val checker = UpdateChecker.of(
        "https://modrinth.com/plugin/bettermodel",
        PLATFORM.jarType().name.lowercase(),
        PLATFORM.version().toString().removeSuffix(".0")
    )
}

private fun versionMessages(onlyNewer: Boolean, format: (VersionType, Component) -> Component): List<Component>? = runCatching {
    val versions = if (onlyNewer) Modrinth.checker.check(PLATFORM.semver()) else Modrinth.checker.latest()
    versions.toComponents { type, version -> format(type, version.toComponent()) }
}.getOrElse {
    if (it !is NoClassDefFoundError && it !is UpdateCheckException) throw it
    it.handleException(VERSION_FAILURE)
    null
}

/** Checks for updates on the caller's worker thread. */
fun versionNotifications(): List<Component> {
    if (!CONFIG.versionCheck()) return emptyList()
    return versionMessages(onlyNewer = true) { type, version ->
        val kind = if (type == VersionType.RELEASE) "release" else "snapshot"
        componentOf("New BetterModel $kind found: ") { append(version) }
    }.orEmpty()
}

internal fun CommandMessages.sendVersionInfo() {
    info("version.search")
    PLATFORM.scheduler().asyncTask {
        val latest = versionMessages(onlyNewer = false) { type, version ->
            val key = if (type == VersionType.RELEASE) "version.release" else "version.snapshot"
            render(key, Context.builder().put("version", version).build())
        }
        val current = render("version.current", Context.builder().put("version", PLATFORM.semver().toString()).build())
        send(OrdelMessageType.INFO, Component.empty(), current, *latest.orEmpty().toTypedArray())
        if (latest == null) warn("version.failed")
    }
}
