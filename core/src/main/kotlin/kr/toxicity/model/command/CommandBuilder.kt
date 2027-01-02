/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.command

import io.github.toxicity188.lexel.context.Context
import io.github.toxicity188.ordel.Ordel
import io.github.toxicity188.ordel.OrdelBuilder
import io.github.toxicity188.ordel.engine.OrdelCommand
import io.github.toxicity188.ordel.help.OrdelUsageToken.*
import io.github.toxicity188.ordel.message.OrdelMessageType
import io.github.toxicity188.ordel.message.OrdelMessages
import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.BetterModelPlatform.ReloadResult.*
import kr.toxicity.model.util.*
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.audience.ForwardingAudience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor.*
import net.kyori.adventure.text.format.Style

private const val LANGUAGE = "lang.yml"

class CommandMessages internal constructor(
    private val audience: Audience,
    private val session: OrdelMessages<*>.Session
) : ForwardingAudience.Single {
    override fun audience() = audience

    fun warn(key: String, name: String? = null) {
        val context = if (name == null) Context.empty() else Context.builder().put("name", name).build()
        audience.sendMessage(session.render(OrdelMessageType.WARN, "messages.$key", context))
    }

    internal fun render(key: String, context: Context = Context.empty()) = session.render("messages.$key", context)

    internal fun info(key: String) = audience.sendMessage(session.render(OrdelMessageType.INFO, "messages.$key", Context.empty()))

    internal fun send(type: OrdelMessageType, vararg lines: Component) {
        audience.sendMessage(componentWithLineOf(*lines.map { session.decorate(type, it, Context.empty()) }.toTypedArray()))
    }

    internal fun reload(ordel: Ordel<*>, refreshed: () -> CommandMessages) {
        PLATFORM.scheduler().asyncTask {
            info("reload.start")
            try {
                ordel.reloadLanguage()
            } catch (error: Exception) {
                warn("reload.language_failed")
                error.handleException("Failed to reload $LANGUAGE")
                return@asyncTask
            }
            when (val result = PLATFORM.reload(refreshed())) {
                is OnReload -> warn("reload.busy")
                is Success -> {
                    val times = Context.builder()
                        .put("total", result.totalTime().withComma())
                        .put("assets", result.assetsTime().withComma())
                        .put("packing", result.packingTime().withComma())
                        .put("models", BetterModel.models().size.withComma())
                        .put("size", result.length().toByteFormat())
                        .put("files", result.packResult.size().withComma())
                        .build()
                    send(
                        OrdelMessageType.INFO,
                        Component.empty(),
                        render("reload.success", times),
                        render("reload.assets", times),
                        render("reload.packing", times),
                        render("reload.models", times),
                        render(if (result.packResult.changed()) "reload.zipped" else "reload.unchanged", times),
                        Component.empty()
                    )
                }
                is Failure -> {
                    send(OrdelMessageType.WARN, Component.empty(), render("reload.failed"), render("reload.log"), Component.empty())
                    result.throwable.handleException("Reload failed.")
                }
            }
        }
    }
}

fun <S : Any> OrdelBuilder<S>.commands(
    audience: (S) -> Audience,
    block: OrdelCommand<S>.((S) -> CommandMessages) -> Unit
): Ordel<S> {
    requireNotNull(PLATFORM.getResource(LANGUAGE)) { "Missing resource: $LANGUAGE" }.use { defaults(it) }
    val ordel = language(DATA_FOLDER.toPath().resolve(LANGUAGE))
        .pageSize(5)
        .helpHeader { _, lines ->
            buildList {
                add(Component.empty())
                lines.forEach {
                    add(it)
                    add(Component.empty())
                }
            }
        }
        .helpDelivery { target, lines -> target.info(*lines.toTypedArray()) }
        .helpIdentity("BetterModel", PLATFORM.semver().toString())
        .usageStyle(LITERAL, Style.style(YELLOW))
        .usageStyle(REQUIRED, Style.style(RED))
        .usageStyle(OPTIONAL, Style.style(DARK_AQUA))
        .usageStyle(FLAG, Style.style(LIGHT_PURPLE))
        .canonicalSuggestions()
        .showPermissions()
        .build()
    fun messages(source: S) = CommandMessages(audience(source), ordel.messages().session(source))
    ordel.register("bettermodel") { root ->
        root.aliases("bm", "model").displayAs("bm").pagedHelp("h")
        root.create("reload", "re", "rl") {
            executesMapped(::messages) { sender, context ->
                sender.reload(ordel) { messages(context.source) }
            }
        }
        root.block(::messages)
    }
    return ordel
}

fun <S : Any> OrdelCommand<S>.versionCommand(messages: (S) -> CommandMessages) = create("version", "v") {
    executesMapped(messages) { sender, _ -> sender.sendVersionInfo() }
}

fun <S : Any> OrdelCommand<S>.create(
    name: String,
    vararg aliases: String,
    block: OrdelCommand<S>.() -> Unit
) {
    command(name).aliases(*aliases).block()
}
