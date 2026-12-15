/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.configuration

import io.github.toxicity188.gaml.config.YamlConfig
import io.github.toxicity188.gaml.tree.YamlMapping
import io.github.toxicity188.gaml.tree.YamlSequence
import kr.toxicity.model.api.BetterModelConfig
import kr.toxicity.model.api.config.DebugConfig
import kr.toxicity.model.api.config.IndicatorConfig
import kr.toxicity.model.api.config.ModuleConfig
import kr.toxicity.model.api.config.PackConfig
import kr.toxicity.model.api.data.blueprint.BlueprintRotationMode
import kr.toxicity.model.api.mount.MountController
import kr.toxicity.model.api.mount.MountControllers
import kr.toxicity.model.api.platform.PlatformItemStack
import kr.toxicity.model.api.platform.PlatformItemTransform
import kr.toxicity.model.api.util.EntityUtil
import java.io.File
import java.util.function.Supplier

internal class BetterModelConfigImpl(
    yaml: YamlConfig,
    bukkit: Boolean,
    itemFactory: (String) -> Supplier<PlatformItemStack>
) : BetterModelConfig {

    private val debug = DebugConfig.from { yaml.getBoolean("debug.$it") }
    private val indicator = IndicatorConfig.from { yaml.getBoolean("indicator.$it") }
    private val module = ModuleConfig.from { yaml.getBoolean("module.$it") }
    private val pack = PackConfig(
        yaml.getBoolean("pack.use-obfuscation"),
        BlueprintRotationMode.valueOf(yaml.getString("pack.rotation-mode")?.trim()?.uppercase() ?: "AUTO"),
        when (val contexts = yaml.get("pack.display-context")) {
            null -> PackConfig.DEFAULT.displayContext()
            is YamlMapping -> PlatformItemTransform.from { yaml.get("pack.display-context.$it", Boolean::class.java) == true }
            is YamlSequence -> contexts.mapTo(mutableSetOf()) { entry ->
                val name = entry.asScalar().asString().trim().lowercase()
                // Older lists used FIRST_PERSON_LEFT_HAND and the corresponding right and third-person names.
                val key = name.replace("_person_", "person_").replace("_hand", "hand")
                PlatformItemTransform.entries.firstOrNull { it != PlatformItemTransform.NONE && it.key() == key }
                    ?: throw IllegalArgumentException("Invalid pack.display-context '$name'.")
            }
            else -> throw IllegalArgumentException("Invalid pack.display-context")
        }
    )
    private val metrics = bukkit && yaml.getBoolean("metrics")
    private val sightTrace = yaml.getBoolean("sight-trace")
    private val mergeWithExternalResources = yaml.getBoolean("merge-with-external-resources")
    private val item = itemFactory(requireNotNull(yaml.getString("item")))
    private val configuredMaxSight = yaml.getDouble("max-sight")
    private val maxSight by lazy {
        if (configuredMaxSight <= 0.0) EntityUtil.renderDistance() else configuredMaxSight
    }
    init {
        if (bukkit) maxSight
    }
    private val minSight = yaml.getDouble("min-sight")
    private val namespace = requireNotNull(yaml.getString("namespace"))
    private val packType = yaml.getString("pack-type")?.let {
        runCatching {
            BetterModelConfig.PackType.valueOf(it.uppercase())
        }.getOrNull()
    } ?: BetterModelConfig.PackType.ZIP
    private val buildFolderLocation = requireNotNull(yaml.getString("build-folder-location")).replace('/', File.separatorChar)
    private val followMobInvisibility = yaml.getBoolean("follow-mob-invisibility")
    private val usePurpurAfk = bukkit && yaml.getBoolean("use-purpur-afk")
    private val versionCheck = yaml.getBoolean("version-check")
    private val defaultMountController = when (yaml.getString("default-mount-controller")?.lowercase()) {
        "invalid" -> MountControllers.INVALID
        "none" -> MountControllers.NONE
        "fly" -> MountControllers.FLY
        else -> MountControllers.WALK
    }
    private val lerpFrameTime = yaml.getInt("lerp-frame-time")
    private val cancelPlayerModelInventory = yaml.getBoolean("cancel-player-model-inventory")
    private val playerHideDelay = yaml.getLong("player-hide-delay").coerceAtLeast(1L)
    private val enableStrictLoading = yaml.getBoolean("enable-strict-loading")

    override fun debug(): DebugConfig = debug
    override fun indicator(): IndicatorConfig = indicator
    override fun module(): ModuleConfig = module
    override fun pack(): PackConfig = pack
    override fun item(): Supplier<PlatformItemStack> = item
    override fun metrics(): Boolean = metrics
    override fun sightTrace(): Boolean = sightTrace
    override fun mergeWithExternalResources(): Boolean = mergeWithExternalResources
    override fun maxSight(): Double = maxSight
    override fun minSight(): Double = minSight
    override fun namespace(): String = namespace
    override fun packType(): BetterModelConfig.PackType = packType
    override fun buildFolderLocation(): String = buildFolderLocation
    override fun followMobInvisibility(): Boolean = followMobInvisibility
    override fun usePurpurAfk(): Boolean = usePurpurAfk
    override fun versionCheck(): Boolean = versionCheck
    override fun defaultMountController(): MountController = defaultMountController
    override fun lerpFrameTime(): Int = lerpFrameTime
    override fun cancelPlayerModelInventory(): Boolean = cancelPlayerModelInventory
    override fun playerHideDelay(): Long = playerHideDelay
    override fun enableStrictLoading(): Boolean = enableStrictLoading
}
