/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit

import io.github.toxicity188.ordel.OrdelRegistration
import kr.toxicity.model.api.BetterModelConfig
import kr.toxicity.model.api.BetterModelEvaluator
import kr.toxicity.model.api.BetterModelLogger
import kr.toxicity.model.api.BetterModelPlatform.ReloadResult
import kr.toxicity.model.api.BetterModelPlatform.ReloadResult.*
import kr.toxicity.model.api.bukkit.BukkitModelEventBus
import kr.toxicity.model.api.bukkit.scheduler.BukkitModelScheduler
import kr.toxicity.model.api.exception.BetterModelInitializationException
import kr.toxicity.model.api.manager.Manager
import kr.toxicity.model.api.manager.ReloadInfo
import kr.toxicity.model.api.nms.NMS
import kr.toxicity.model.api.pack.PackZipper
import kr.toxicity.model.api.version.MinecraftVersion
import kr.toxicity.model.bukkit.util.ADVENTURE_PLATFORM
import kr.toxicity.model.bukkit.util.audience
import kr.toxicity.model.bukkit.util.registerListener
import kr.toxicity.model.manager.GlobalManager
import kr.toxicity.model.manager.ReloadPipeline
import kr.toxicity.model.util.*
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.format.NamedTextColor.*
import org.bukkit.Bukkit
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.server.ServerLoadEvent
import org.semver4j.Semver
import java.io.File
import java.util.function.Consumer

abstract class BetterModelPlugin : AbstractBetterModelPlugin() {

    private var commands: OrdelRegistration? = null

    protected abstract fun registerCommands(): OrdelRegistration

    private lateinit var props: BetterModelProperties

    override fun onLoad() {
        super.onLoad()
        props = runCatching {
            BetterModelProperties(this)
        }.getOrElse {
            warn(
                "Unable to start BetterModel.".toComponent(),
                "Reason: ${it.message ?: "Unknown"}".toComponent(RED),
                "Stack trace: ${it.stackTraceToString()}".toComponent(RED),
                "Plugin will be automatically disabled.".toComponent(DARK_RED)
            )
            return Bukkit.getPluginManager().disablePlugin(this)
        }
    }

    override fun onEnable() {
        props.managers.values.forEach(GlobalManager::start)
        ADVENTURE_PLATFORM
        if (isSnapshot) warn(
            "This build is dev version: be careful to use it!".toComponent(),
            "Build number: ${props.snapshot}".toComponent(LIGHT_PURPLE)
        )
        commands = registerCommands()
        registerListener(object : Listener {
            @EventHandler
            fun PlayerJoinEvent.join() {
                if (!player.isOp) return
                props.scheduler.asyncTask {
                    versionNotifications().forEach { player.audience().info(it) }
                }
            }

            @EventHandler
            fun ServerLoadEvent.load() {
                if (skipInitialReload || type != ServerLoadEvent.LoadType.STARTUP) return
                when (val result = reload(ReloadInfo(true, Audience.empty()))) {
                    is Failure -> result.throwable.handleException("Unable to load plugin properly.")
                    is OnReload -> throw BetterModelInitializationException("Plugin load failed because a reload is already in progress.")
                    is Success -> info(
                        "Plugin is loaded. (${result.totalTime().withComma()} ms)".toComponent(GREEN),
                        "Minecraft version: ${props.version}, NMS version: ${props.nms.version()}".toComponent(AQUA),
                        "Platform: ${
                            when {
                                IS_FOLIA -> "Folia"
                                IS_PURPUR -> "Purpur"
                                IS_PAPER -> "Paper"
                                else -> "Bukkit"
                            }
                        }".toComponent(AQUA)
                    )
                }
            }
        })
    }

    override fun onDisable() {
        commands?.close()
        commands = null
        if (firstLoad.get()) props.managers.values.forEach(GlobalManager::end)
        ADVENTURE_PLATFORM?.close()
    }

    override fun reload(info: ReloadInfo): ReloadResult {
        if (!onReload.compareAndSet(false, true)) return OnReload.INSTANCE
        return runCatching {
            if (!info.skipConfig) props.reloadConfig()
            val zipper = PackZipper.zipper().also(props.reloadStartTask)
            ReloadPipeline(
                config().indicator().options.toIndicator(info)
            ).use { pipeline ->
                val time = System.currentTimeMillis()
                props.managers.values.forEach {
                    it.reload(pipeline, zipper)
                }
                Success(
                    firstLoad.compareAndSet(false, true),
                    System.currentTimeMillis() - time,
                    config().packType().toGenerator().create(zipper, pipeline.apply {
                        status = ReloadPipeline.Stage.GENERATING
                        goal = zipper.size()
                    })
                )
            }
        }.getOrElse {
            Failure(it)
        }.apply {
            onReload.set(false)
        }.also(props.reloadEndTask)
    }

    override fun dataFolder(): File = dataFolder
    override fun logger(): BetterModelLogger = logger
    override fun scheduler(): BukkitModelScheduler = props.scheduler
    override fun evaluator(): BetterModelEvaluator = props.evaluator
    override fun eventBus(): BukkitModelEventBus = props.eventbus
    override fun <T : Manager> manager(managerClass: Class<T>): T = managerClass.cast(props.managers[managerClass])

    override fun config(): BetterModelConfig = props.config
    override fun version(): MinecraftVersion = props.version
    override fun semver(): Semver = props.semver
    override fun nms(): NMS = props.nms
    override fun isSnapshot(): Boolean = props.snapshot > 0

    @Synchronized
    override fun addReloadStartHandler(consumer: Consumer<PackZipper>) {
        val previous = props.reloadStartTask
        props.reloadStartTask = {
            previous(it)
            consumer.accept(it)
        }
    }

    @Synchronized
    override fun addReloadEndHandler(consumer: Consumer<ReloadResult>) {
        val previous = props.reloadEndTask
        props.reloadEndTask = {
            previous(it)
            consumer.accept(it)
        }
    }
}
