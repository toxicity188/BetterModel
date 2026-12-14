/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import com.google.gson.GsonBuilder
import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.config.DebugConfig
import kr.toxicity.model.api.util.LogUtil
import kr.toxicity.model.api.util.PackUtil
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import java.io.InputStream
import java.io.InputStreamReader
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.concurrent.Executors

val PLATFORM
    get() = BetterModel.platform()
val CONFIG
    get() = BetterModel.config()
val DATA_FOLDER
    get() = PLATFORM.dataFolder()

fun info(vararg message: Component) = PLATFORM.logger().info(*message)
fun warn(vararg message: Component) = PLATFORM.logger().warn(*message)
inline fun debugPack(lazyMessage: () -> Component) {
    if (CONFIG.debug().has(DebugConfig.DebugOption.PACK)) info(componentOf(
        "[${Thread.currentThread().name}] ".toComponent(NamedTextColor.YELLOW),
        lazyMessage()
    ))
}

fun Throwable.handleException(message: String) = LogUtil.handleException(message, this)

inline fun <T> Result<T>.handleFailure(lazyMessage: () -> String) = onFailure {
    it.handleException(lazyMessage())
}

fun String.toPackName() = PackUtil.toPackName(this)

private val GSON = GsonBuilder().disableHtmlEscaping().create()
private val HTTP_CLIENT by lazy {
    HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .executor(Executors.newVirtualThreadPerTaskExecutor())
        .build()
}

internal fun <T : Any> httpClient(block: HttpClient.() -> T): Result<T> = try {
    Result.success(HTTP_CLIENT.block())
} catch (e: Exception) {
    Result.failure(e)
}

fun buildHttpRequest(builder: HttpRequest.Builder.() -> Unit): HttpRequest = HttpRequest.newBuilder().apply(builder).build()

fun <T> HttpResponse<InputStream>.toJson(clazz: Class<T>): T = body().use {
    InputStreamReader(it, StandardCharsets.UTF_8).use { reader -> GSON.fromJson(reader, clazz) }
}
