/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.configuration

import io.github.toxicity188.gaml.GamlBuilder
import io.github.toxicity188.gaml.config.YamlConfig
import io.github.toxicity188.gaml.config.update.UpdatePolicy
import io.github.toxicity188.gaml.tree.YamlScalar
import kr.toxicity.model.api.BetterModelConfig
import kr.toxicity.model.api.platform.PlatformItemStack
import kr.toxicity.model.util.DATA_FOLDER
import kr.toxicity.model.util.PLATFORM
import java.io.File
import java.nio.file.Files
import java.util.function.Supplier

enum class PluginConfiguration(private val resource: String) {
    CONFIG("config.yml");

    private val gaml = GamlBuilder().coerceScalars().create()
    private val policy = UpdatePolicy(
        UpdatePolicy.Missing.ADD,
        UpdatePolicy.Unknown.REMOVE,
        UpdatePolicy.Comments.REPLACE,
        UpdatePolicy.Mismatch.KEEP,
        UpdatePolicy.Nulls.USE_DEFAULT,
        UpdatePolicy.Order.DEFAULTS_FIRST,
        emptySet()
    )

    fun create(bukkit: Boolean, itemFactory: (String) -> Supplier<PlatformItemStack>): BetterModelConfig {
        val defaults = requireNotNull(PLATFORM.getResource(resource)) { "Missing resource: $resource" }.use { it.readBytes() }
        return create(DATA_FOLDER.resolve(resource), defaults, bukkit, itemFactory)
    }

    internal fun create(file: File, defaults: ByteArray, bukkit: Boolean, itemFactory: (String) -> Supplier<PlatformItemStack>): BetterModelConfig {
        val yaml = YamlConfig.builder(file.toPath())
            .gaml(gaml)
            .defaults(defaults.inputStream())
            .versionPath("config-version")
            .updatePolicy(policy)
            .backup(true)
            .autoUpdate(false)
            .autoSave(false)
            .build()
        val merged = yaml.update().apply {
            warnings.forEach { warning ->
                require(yaml.get(warning.path()) is YamlScalar) { "Invalid configuration at ${warning.path()}" }
            }
        }
        return BetterModelConfigImpl(yaml, bukkit, itemFactory).apply {
            if (merged.changed() || !file.exists()) {
                Files.createDirectories(file.toPath().toAbsolutePath().parent)
                yaml.save()
            }
        }
    }
}
