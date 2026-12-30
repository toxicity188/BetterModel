/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import io.github.toxicity188.ordel.Ordel
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter
import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.BetterModelPlatform
import kr.toxicity.model.command.CommandMessages
import kr.toxicity.model.command.commands
import kr.toxicity.model.command.versionCommand
import kr.toxicity.model.manager.ReloadPipeline
import kr.toxicity.model.manager.debug.BossBarIndicator
import net.kyori.adventure.audience.Audience
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import org.junit.jupiter.api.io.TempDir
import org.semver4j.Semver
import java.io.File
import java.lang.reflect.Proxy
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VersionsTest {
    @TempDir
    lateinit var folder: File

    @Test
    fun disabledNotificationsSkipLookupButManualCheckStillRunsAsynchronously() {
        val tasks = mutableListOf<Runnable>()
        fun stub(type: Class<*>): Any = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
            when (method.name) {
                "config", "scheduler" -> stub(method.returnType)
                "dataFolder" -> folder
                "semver" -> Semver.coerce("1.2.3")
                "getResource" -> javaClass.getResourceAsStream("/" + args.single())
                "versionCheck" -> false
                "asyncTask" -> {
                    tasks += args.single() as Runnable
                    stub(method.returnType)
                }
                else -> error("Unexpected call before async execution: $method")
            }
        }
        BetterModel.register(stub(BetterModelPlatform::class.java) as BetterModelPlatform)

        assertTrue(versionNotifications().isEmpty())
        assertTrue(tasks.isEmpty())
        val output = mutableListOf<Component>()
        val audience = object : Audience {
            override fun sendMessage(message: Component) {
                output += message
            }
        }
        val adapter = object : OrdelSenderAdapter<Locale> {
            override fun audience(sender: Locale) = audience
            override fun locale(sender: Locale) = sender
            override fun isPlayer(sender: Locale) = true
            override fun hasPermission(sender: Locale, permission: String) = true
        }
        val ordel = Ordel.builder(adapter).commands(adapter::audience) { versionCommand(it) }
        fun messages(locale: Locale) = CommandMessages(audience, ordel.messages().session(locale))
        fun Component.plain(): String = ((this as? TextComponent)?.content() ?: "") +
            children().joinToString("") { it.plain() }

        assertEquals(1, ordel.engine().execute(Locale.ENGLISH, "bm v"))
        assertEquals(1, tasks.size)
        assertEquals(" [!] Checking for updates…", output.single().plain())
        assertEquals(1, ordel.engine().execute(Locale.ENGLISH, "bm"))
        assertEquals(
            listOf(" [!] ", " [!] ------ BetterModel 1.2.3 ------", " [!] ", " [!]  [Wiki] [Download] [Discord]", " [!] "),
            output.last().plain().lines().take(5)
        )

        val session = ordel.messages().session(Locale.ENGLISH)
        for (command in listOf("test", "play", "hide", "show")) {
            assertTrue(session.contains("commands.bettermodel.$command.description"))
            assertTrue(session.contains("commands.fabric.$command"))
        }
        val language = folder.resolve("lang.yml")
        assertTrue(language.readText().startsWith("config-version: 1"))
        val status = ReloadPipeline.Status(0F, 0, 10, ReloadPipeline.Stage.STARTING, null)
        assertEquals("시작 중... [알 수 없음] (0 / 10)", BossBarIndicator(messages(Locale.KOREA)).title(status).plain())
        val generating = status.copy(stage = ReloadPipeline.Stage.GENERATING, target = "<red>test")
        assertEquals("Generating files... [<red>test] (0 / 10)", BossBarIndicator(messages(Locale.ITALIAN)).title(generating).plain())
        for ((locale, expected) in mapOf(
            Locale.KOREA to "애니메이션을 찾을 수 없습니다: walk",
            Locale.CHINA to "找不到动画：walk",
            Locale.TAIWAN to "找不到動畫：walk",
            Locale.FRENCH to "Animation introuvable : walk",
            Locale.JAPAN to "アニメーションが見つかりません：walk",
            Locale.GERMANY to "Animation nicht gefunden: walk",
            Locale.forLanguageTag("es-ES") to "No se encontró la animación: walk",
            Locale.forLanguageTag("pt-BR") to "Animação não encontrada: walk",
            Locale.forLanguageTag("ru-RU") to "Анимация не найдена: walk"
        )) {
            messages(locale).warn("animation_missing", "walk")
            assertTrue(output.last().plain().endsWith(expected))
        }

        language.writeText(language.readText().replace(
            "모델을 찾을 수 없습니다: [context:name]",
            "Unknown (ko) [context:name]"
        ))
        ordel.reloadLanguage()
        messages(Locale.KOREA).warn("model_missing", "<red>dragon")
        assertTrue(output.last().plain().endsWith("Unknown (ko) <red>dragon"))
        messages(Locale.ITALIAN).warn("model_missing", "dragon")
        assertTrue(output.last().plain().endsWith("Model not found: dragon"))
    }
}
