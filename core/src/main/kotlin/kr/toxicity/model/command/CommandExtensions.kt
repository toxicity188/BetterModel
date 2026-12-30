/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.command

import com.mojang.brigadier.arguments.StringArgumentType.string
import com.mojang.brigadier.context.CommandContext
import io.github.toxicity188.ordel.engine.OrdelArgument
import io.github.toxicity188.ordel.engine.OrdelArgument.strings
import io.github.toxicity188.ordel.engine.OrdelCommand
import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.data.renderer.ModelRenderer

fun <S : Any> OrdelCommand<S>.optional(argument: OrdelArgument<*>): OrdelCommand<S> =
    optional(argument.name(), argument.type())

fun <T : Any> OrdelArgument<T>.getOrNull(context: CommandContext<*>): T? =
    if (OrdelArgument.present(context, name())) get(context) else null

fun <S : Any> OrdelCommand<S>.modelArgument(): OrdelCommand<S> = required("model", string())
    .suggests(strings { BetterModel.modelKeys() })

fun <S : Any> OrdelCommand<S>.animationArgument(key: String, lookup: (String) -> ModelRenderer?): OrdelCommand<S> =
    required("animation", string()).suggests(strings { context ->
        lookup(context.getArgument(key, String::class.java))?.animations()?.keys ?: emptySet()
    })

fun <S : Any, E : Enum<E>> OrdelCommand<S>.optionalEnum(name: String, type: Class<E>): OrdelCommand<S> =
    optional(name, string()).suggests(strings { type.enumConstants.map { it.name.lowercase() } })

inline fun CommandContext<*>.limb(key: String, notFound: (String) -> ModelRenderer) =
    string(key) { BetterModel.limbOrNull(it) ?: notFound(it) }

inline fun CommandContext<*>.model(key: String, notFound: (String) -> ModelRenderer) =
    string(key) { BetterModel.modelOrNull(it) ?: notFound(it) }

inline fun <T> CommandContext<*>.string(key: String, mapper: (String) -> T) = mapper(getArgument(key, String::class.java))

inline fun <reified T : Any> CommandContext<*>.nullable(key: String): T? =
    OrdelArgument.getOrNull(this, key, T::class.javaObjectType)

inline fun <reified T : Enum<T>> CommandContext<*>.enumOrDefault(key: String, default: T): T =
    if (OrdelArgument.present(this, key)) OrdelArgument.enumValue(this, key, T::class.java) else default
