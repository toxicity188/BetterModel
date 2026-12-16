/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.configuration

import kr.toxicity.model.api.data.blueprint.BlueprintRotationMode
import kr.toxicity.model.api.platform.PlatformItemTransform
import kr.toxicity.model.api.version.MinecraftVersion
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.function.Supplier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PluginConfigurationTest {
    @TempDir
    lateinit var directory: File

    private val defaults = requireNotNull(javaClass.getResource("/config.yml")).readBytes()
    private val file get() = directory.resolve("config.yml")

    private fun load() = PluginConfiguration.CONFIG.create(file, defaults, bukkit = false) {
        Supplier { error("Unexpected item access") }
    }

    private fun withDisplayContext(value: String): String {
        val yaml = defaults.decodeToString()
        return yaml.substringBefore("  display-context:") + value + yaml.substringAfter("    on_shelf: false")
    }

    @Test
    fun automaticModeDefersVersionSelection() {
        val mode = load().pack().rotationMode
        assertEquals(BlueprintRotationMode.AUTO, mode)
        assertEquals(BlueprintRotationMode.LEGACY, mode.resolve(MinecraftVersion.V1_21_10))
        assertEquals(BlueprintRotationMode.FREE, mode.resolve(MinecraftVersion.V1_21_11))
        assertEquals(BlueprintRotationMode.FREE, mode.resolve(MinecraftVersion.V26_1))
        file.writeText(file.readLines().filterNot { it.trimStart().startsWith("rotation-mode:") }.joinToString("\n"))
        assertEquals(BlueprintRotationMode.AUTO, load().pack().rotationMode)
    }

    @Test
    fun migratesVersionOneWithoutOverwritingUserSettings() {
        file.writeText(
            """
            config-version: 1
            pack:
              use-obfuscation: false
            namespace: custom
            pack-type: folder
            version-check: false
            """.trimIndent()
        )
        assertEquals(BlueprintRotationMode.AUTO, load().pack().rotationMode)
        val migrated = file.readText()
        assertTrue("config-version: 2" in migrated)
        assertTrue("rotation-mode: AUTO" in migrated)
        val reloaded = load()
        assertEquals(setOf(PlatformItemTransform.FIXED), reloaded.pack().displayContext())
        assertEquals(BlueprintRotationMode.AUTO, reloaded.pack().rotationMode)
        assertEquals(false, reloaded.pack().useObfuscation)
        assertEquals("custom", reloaded.namespace())
        assertEquals("FOLDER", reloaded.packType().name)
        assertEquals(false, reloaded.versionCheck())
        assertEquals(migrated, file.readText())
    }

    @Test
    fun versionTwoWithoutDisplayContextsKeepsFixedWithoutRewriting() {
        val original = withDisplayContext("")
        file.writeText(original)
        assertEquals(setOf(PlatformItemTransform.FIXED), load().pack().displayContext())
        assertEquals(original, file.readText())
    }

    @Test
    fun preservesDisplayContextsAcrossMigration() {
        file.writeText(
            """
            config-version: 1
            pack:
              display-context:
                fixed: false
                head: true
                gui: true
                firstperson_lefthand: true
            """.trimIndent()
        )
        val expected = setOf(PlatformItemTransform.HEAD, PlatformItemTransform.GUI, PlatformItemTransform.FIRSTPERSON_LEFTHAND)
        val mode = load().pack().rotationMode
        assertEquals(expected, mode.resolve(MinecraftVersion.V1_21_10).displayContext())
        assertTrue(mode.resolve(MinecraftVersion.V1_21_11).displayContext().isEmpty())
        assertEquals(expected, load().pack().displayContext())
    }

    @Test
    fun readsPreviousVersionTwoListsWithoutRewriting() {
        val original = withDisplayContext("  display-context: [HEAD, gui, HEAD, FIRST_PERSON_LEFT_HAND, thirdperson_righthand, ON_SHELF]")
        file.writeText(original)
        val expected = setOf(
            PlatformItemTransform.HEAD,
            PlatformItemTransform.GUI,
            PlatformItemTransform.FIRSTPERSON_LEFTHAND,
            PlatformItemTransform.THIRDPERSON_RIGHTHAND,
            PlatformItemTransform.ON_SHELF
        )
        assertEquals(expected, load().pack().displayContext())
        assertEquals(original, file.readText())
    }

    @Test
    fun acceptsEmptyDisplayContextsAndRejectsInvalidEntries() {
        for (value in listOf("[]", "{fixed: false}")) {
            file.writeText(withDisplayContext("  display-context: $value"))
            assertTrue(load().pack().displayContext().isEmpty())
        }
        for (value in listOf("[NONE]", "[GUI, NONE]", "[unknown]")) {
            val original = withDisplayContext("  display-context: $value")
            file.writeText(original)
            val error = assertFailsWith<IllegalArgumentException> { load() }
            assertTrue("pack.display-context" in error.message.orEmpty())
            assertEquals(original, file.readText())
        }
    }

    @Test
    fun preservesExplicitLegacyAcrossMigration() {
        file.writeText("config-version: 1\npack:\n  rotation-mode: legacy\n")
        assertEquals(BlueprintRotationMode.LEGACY, load().pack().rotationMode)
        assertEquals(BlueprintRotationMode.LEGACY, load().pack().rotationMode.resolve(MinecraftVersion.V26_1))
    }

    @Test
    fun preservesExplicitFreeForNewerClientsOnOlderServers() {
        file.writeText("config-version: 1\npack:\n  rotation-mode: free\n")
        assertEquals(BlueprintRotationMode.FREE, load().pack().rotationMode)
        assertEquals(BlueprintRotationMode.FREE, load().pack().rotationMode.resolve(MinecraftVersion.V1_21_10))
    }
}
