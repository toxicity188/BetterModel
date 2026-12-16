/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import io.github.toxicity188.updatechecker.UpdateCheckException
import io.github.toxicity188.updatechecker.UpdateChecker
import io.github.toxicity188.updatechecker.VersionType
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component

private const val VERSION_FAILURE = "Unable to get BetterModel's version info."

private object Modrinth {
    val checker = UpdateChecker.of(
        "https://modrinth.com/plugin/bettermodel",
        PLATFORM.jarType().name.lowercase(),
        PLATFORM.version().toString().removeSuffix(".0")
    )
}

private fun versionMessages(onlyNewer: Boolean): List<Component>? = runCatching {
    if (onlyNewer) {
        Modrinth.checker.check(PLATFORM.semver()).toComponents { type, version ->
            val kind = if (type == VersionType.RELEASE) "release" else "snapshot"
            componentOf("New BetterModel $kind found: ") { append(version.toComponent()) }
        }
    } else {
        Modrinth.checker.latest().toComponents()
    }
}.getOrElse {
    if (it !is NoClassDefFoundError && it !is UpdateCheckException) throw it
    it.handleException(VERSION_FAILURE)
    null
}

/** Checks for updates on the caller's worker thread. */
fun versionNotifications(): List<Component> {
    if (!CONFIG.versionCheck()) return emptyList()
    return versionMessages(onlyNewer = true).orEmpty()
}

fun Audience.sendVersionInfo() {
    info("Searching version, please wait...")
    PLATFORM.scheduler().asyncTask {
        val current = "Current: ${PLATFORM.semver()}".toComponent()
        val latest = versionMessages(onlyNewer = false)
        info(emptyComponentOf(), current, *latest.orEmpty().toTypedArray())
        if (latest == null) warn(VERSION_FAILURE)
    }
}
