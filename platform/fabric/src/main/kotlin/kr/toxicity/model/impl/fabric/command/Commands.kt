/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.impl.fabric.command

import com.mojang.brigadier.arguments.BoolArgumentType.bool
import com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg
import com.mojang.brigadier.arguments.StringArgumentType.string
import com.mojang.brigadier.context.CommandContext
import io.github.toxicity188.ordel.OrdelRegistration
import io.github.toxicity188.ordel.engine.OrdelArgument
import io.github.toxicity188.ordel.engine.OrdelArgument.strings
import io.github.toxicity188.ordel.fabric.OrdelFabric
import io.github.toxicity188.ordel.fabric.OrdelFabricArguments
import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.animation.AnimationIterator
import kr.toxicity.model.api.animation.AnimationModifier
import kr.toxicity.model.api.mod.platform.ModLocation
import kr.toxicity.model.api.tracker.EntityHideOption
import kr.toxicity.model.api.tracker.ModelScaler
import kr.toxicity.model.api.tracker.Tracker
import kr.toxicity.model.api.tracker.TrackerModifier
import kr.toxicity.model.command.*
import kr.toxicity.model.impl.fabric.audience.AudiencePlayer
import kr.toxicity.model.impl.fabric.audience.AudienceSourceStack
import kr.toxicity.model.impl.fabric.toRegistry
import kr.toxicity.model.impl.fabric.toTracker
import kr.toxicity.model.impl.fabric.wrap
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.arguments.coordinates.Vec3Argument
import net.minecraft.core.BlockPos
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.phys.Vec3

private val playerArgument = OrdelFabricArguments.player("source")
private val playersArgument = OrdelFabricArguments.players("source")
private val entitiesArgument = OrdelFabricArguments.entities("entities")
private val typeArgument = OrdelFabricArguments.entityType("type")
private val spawnLocation = OrdelFabricArguments.vec3("location")

private fun audience(source: CommandSourceStack) = source.player?.let { AudiencePlayer(source, it) } ?: AudienceSourceStack(source)

fun startFabricCommand(): OrdelRegistration {
    val ordel = OrdelFabric.builderWithPermissions().commands(::audience) { messages ->
        create("spawn", "s") {
            modelArgument()
                .optional(typeArgument)
                .optional("scale", doubleArg(0.0625, 16.0))
                .optional(spawnLocation)
                .requires { it.player != null }
                .executesMapped(messages, ::spawn)
        }
        create("test", "t") {
            description("commands.fabric.test")
            modelArgument()
                .animationArgument("model", BetterModel::modelOrNull)
                .optional(playerArgument)
                .optional("location", Vec3Argument.vec3(false))
                .executesMapped(messages, ::test)
        }
        create("disguise", "d") {
            modelArgument()
                .optional("scaling", bool())
                .requires { it.player != null }
                .executesMapped(messages, ::disguise)
        }
        create("undisguise", "ud") {
            requires { it.player != null }
                .optional("model", string())
                .suggests(strings { ctx -> ctx.source.player?.toRegistry()?.trackers()?.map(Tracker::name) ?: emptyList() })
                .executesMapped(messages, ::undisguise)
        }
        create("play", "p") {
            description("commands.fabric.play")
            required("limb", string()).suggests(strings { BetterModel.limbKeys() })
                .animationArgument("limb", BetterModel::limbOrNull)
                .optionalEnum("loop_type", AnimationIterator.Type::class.java)
                .optional("hide", bool())
                .requires { it.player != null }
                .executesMapped(messages, ::play)
        }
        versionCommand(messages)
        create("hide") {
            description("commands.fabric.hide")
            modelArgument()
                .argument(playersArgument)
                .argument(entitiesArgument)
                .executesMapped(messages, ::hide)
        }
        create("show") {
            description("commands.fabric.show")
            modelArgument()
                .argument(playersArgument)
                .argument(entitiesArgument)
                .executesMapped(messages, ::show)
        }
    }
    return OrdelFabric.registerWithPermissions(ordel)
}

private fun hide(messages: CommandMessages, context: CommandContext<CommandSourceStack>) {
    val model = context.getArgument("model", String::class.java)
    val players = playersArgument.get(context).map { it.connection.wrap() }
    var success = false
    for (entity in entitiesArgument.get(context)) {
        val tracker = entity.toTracker(model) ?: continue
        for (player in players) {
            if (tracker.hide(player)) success = true
        }
    }
    if (!success) messages.warn("hide_failed")
}

private fun show(messages: CommandMessages, context: CommandContext<CommandSourceStack>) {
    val model = context.getArgument("model", String::class.java)
    val players = playersArgument.get(context).map { it.connection.wrap() }
    var success = false
    for (entity in entitiesArgument.get(context)) {
        val tracker = entity.toTracker(model) ?: continue
        for (player in players) {
            if (tracker.show(player)) success = true
        }
    }
    if (!success) messages.warn("show_failed")
}

private fun disguise(messages: CommandMessages, context: CommandContext<CommandSourceStack>) {
    val player = context.source.playerOrException
    val scaling = if (context.nullable<Boolean>("scaling") != false) ModelScaler.entity() else ModelScaler.defaultScaler()
    context.model("model") { return messages.warn("model_missing", it) }.getOrCreate(player.connection.wrap(), TrackerModifier.DEFAULT) {
        it.scaler(scaling)
    }
}

private fun undisguise(messages: CommandMessages, context: CommandContext<CommandSourceStack>) {
    val player = context.source.playerOrException
    val model = context.nullable<String>("model")
    if (model != null) {
        player.toTracker(model)?.close() ?: messages.warn("disguise_missing", model)
    } else player.toRegistry()?.close() ?: messages.warn("no_disguise")
}

private fun spawn(messages: CommandMessages, context: CommandContext<CommandSourceStack>) {
    val player = context.source.playerOrException
    val model = context.model("model") { return messages.warn("model_missing", it) }
    val type = typeArgument.getOrNull(context) ?: EntityTypes.HUSK
    val scale = context.nullable<Double>("scale") ?: 1.0
    val loc = spawnLocation.getOrNull(context)
    type.spawn(
        player.level(),
        loc?.let(BlockPos::containing) ?: player.blockPosition(),
        EntitySpawnReason.COMMAND
    )?.let { entity ->
        model.create(entity.wrap(), TrackerModifier.DEFAULT) { tracker -> tracker.scaler(ModelScaler.entity().multiply(scale.toFloat())) }
    } ?: messages.warn("spawn_blocked")
}

private fun play(messages: CommandMessages, context: CommandContext<CommandSourceStack>) {
    val player = context.source.playerOrException
    val limb = context.limb("limb") { return messages.warn("limb_missing", it) }
    val animation = context.string("animation") { limb.animation(it).orElse(null) ?: return messages.warn("animation_missing", it) }
    val loopType = context.enumOrDefault("loop_type", AnimationIterator.Type.PLAY_ONCE)
    val hide = context.nullable<Boolean>("hide") != false
    limb.getOrCreate(player.connection.wrap(), TrackerModifier.DEFAULT) {
        it.hideOption(if (hide) EntityHideOption.DEFAULT else EntityHideOption.FALSE)
    }.run {
        if (!animate(animation, AnimationModifier(0, 0, loopType), ::close)) close()
    }
}

private fun test(messages: CommandMessages, context: CommandContext<CommandSourceStack>) {
    val model = context.model("model") { return messages.warn("model_missing", it) }
    val animation = context.string("animation") { str -> model.animation(str).orElse(null) ?: return messages.warn("animation_missing", str) }
    val player = playerArgument.getOrNull(context) ?: context.source.player ?: return messages.warn("source_missing")
    val location = if (OrdelArgument.present(context, "location")) Vec3Argument.getVec3(context, "location")
    else player.position()
        .add(Vec3(0.0, 0.0, 10.0).yRot(-Math.toRadians(player.yRot.toDouble()).toFloat()))

    model.create(ModLocation.of(
        player.level(),
        location.x,
        location.y,
        location.z,
        player.xRot,
        player.yRot + 180
    )).run {
        spawn(player.connection.wrap())
        animate(animation, AnimationModifier(0, 0, AnimationIterator.Type.PLAY_ONCE), ::close)
    }
}
