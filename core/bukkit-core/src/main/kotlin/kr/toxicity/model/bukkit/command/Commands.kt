/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit.command

import com.mojang.brigadier.arguments.BoolArgumentType.bool
import com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg
import com.mojang.brigadier.arguments.StringArgumentType.string
import com.mojang.brigadier.context.CommandContext
import io.github.toxicity188.ordel.Ordel
import io.github.toxicity188.ordel.OrdelBuilder
import io.github.toxicity188.ordel.argument.OrdelBukkitArguments
import io.github.toxicity188.ordel.engine.OrdelArgument.strings
import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.animation.AnimationIterator
import kr.toxicity.model.api.animation.AnimationModifier
import kr.toxicity.model.api.tracker.EntityHideOption
import kr.toxicity.model.api.tracker.ModelScaler
import kr.toxicity.model.api.tracker.Tracker
import kr.toxicity.model.api.tracker.TrackerModifier
import kr.toxicity.model.bukkit.audience.AudiencePlayer
import kr.toxicity.model.bukkit.audience.AudienceSender
import kr.toxicity.model.bukkit.util.toRegistry
import kr.toxicity.model.bukkit.util.toTracker
import kr.toxicity.model.bukkit.util.wrap
import kr.toxicity.model.command.*
import org.bukkit.command.CommandSender
import org.bukkit.entity.EntityType
import org.bukkit.entity.Player
import org.bukkit.util.Vector

private val playerArgument = OrdelBukkitArguments.player("player")
private val playersArgument = OrdelBukkitArguments.players("player")
private val entitiesArgument = OrdelBukkitArguments.entities("entities")
private val locationArgument = OrdelBukkitArguments.vec3("location")

private fun audience(sender: CommandSender) = if (sender is Player) AudiencePlayer(sender) else AudienceSender(sender)

fun OrdelBuilder<CommandSender>.bukkitCommands(): Ordel<CommandSender> =
    commands(::audience) { messages ->
        create("spawn", "s") {
            modelArgument()
                .optionalEnum("type", EntityType::class.java)
                .optional("scale", doubleArg(0.0625, 16.0))
                .optional(locationArgument)
                .senderType(Player::class.java)
                .executesMapped(messages, ::spawn)
        }
        create("test", "t") {
            modelArgument()
                .animationArgument("model", BetterModel::modelOrNull)
                .optional(playerArgument)
                .optional(locationArgument)
                .executesMapped(messages, ::test)
        }
        create("disguise", "d") {
            modelArgument()
                .optional("scaling", bool())
                .senderType(Player::class.java)
                .executesMapped(messages, ::disguise)
        }
        create("undisguise", "ud") {
            senderType(Player::class.java)
                .optional("model", string())
                .suggests(strings { ctx -> (ctx.source as? Player)?.toRegistry()?.trackers()?.map(Tracker::name) ?: emptyList() })
                .executesMapped(messages, ::undisguise)
        }
        create("play", "p") {
            required("limb", string()).suggests(strings { BetterModel.limbKeys() })
                .animationArgument("limb", BetterModel::limbOrNull)
                .optionalEnum("loop_type", AnimationIterator.Type::class.java)
                .optional("hide", bool())
                .senderType(Player::class.java)
                .executesMapped(messages, ::play)
        }
        create("hide") {
            modelArgument()
                .argument(playersArgument)
                .argument(entitiesArgument)
                .executesMapped(messages, ::hide)
        }
        create("show") {
            modelArgument()
                .argument(playersArgument)
                .argument(entitiesArgument)
                .executesMapped(messages, ::show)
        }
        versionCommand(messages)
    }

private fun hide(messages: CommandMessages, context: CommandContext<CommandSender>) {
    val model = context.getArgument("model", String::class.java)
    val players = playersArgument.get(context).map { it.wrap() }
    var success = false
    for (entity in entitiesArgument.get(context)) {
        val tracker = entity.toTracker(model) ?: continue
        for (player in players) {
            if (tracker.hide(player)) success = true
        }
    }
    if (!success) messages.warn("hide_failed")
}

private fun show(messages: CommandMessages, context: CommandContext<CommandSender>) {
    val model = context.getArgument("model", String::class.java)
    val players = playersArgument.get(context).map { it.wrap() }
    var success = false
    for (entity in entitiesArgument.get(context)) {
        val tracker = entity.toTracker(model) ?: continue
        for (player in players) {
            if (tracker.show(player)) success = true
        }
    }
    if (!success) messages.warn("show_failed")
}

private fun disguise(messages: CommandMessages, context: CommandContext<CommandSender>) {
    val player = context.source as Player
    val scaling = if (context.nullable<Boolean>("scaling") != false) ModelScaler.entity() else ModelScaler.defaultScaler()
    context.model("model") { return messages.warn("model_missing", it) }.getOrCreate(player.wrap(), TrackerModifier.DEFAULT) {
        it.scaler(scaling)
    }
}

private fun undisguise(messages: CommandMessages, context: CommandContext<CommandSender>) {
    val player = context.source as Player
    val model = context.nullable<String>("model")
    if (model != null) {
        player.toTracker(model)?.close() ?: messages.warn("disguise_missing", model)
    } else player.toRegistry()?.close() ?: messages.warn("no_disguise")
}

private fun spawn(messages: CommandMessages, context: CommandContext<CommandSender>) {
    val player = context.source as Player
    val model = context.model("model") { return messages.warn("model_missing", it) }
    val type = context.enumOrDefault("type", EntityType.HUSK)
    val scale = context.nullable<Double>("scale") ?: 1.0
    val loc = locationArgument.getOrNull(context) ?: player.location
    loc.run {
        (world ?: player.world).spawnEntity(
            this,
            type
        )
    }.takeIf {
        it.isValid
    }?.let { entity ->
        model.create(entity.wrap(), TrackerModifier.DEFAULT) { tracker -> tracker.scaler(ModelScaler.entity().multiply(scale.toFloat())) }
    } ?: messages.warn("spawn_blocked")
}

private fun play(messages: CommandMessages, context: CommandContext<CommandSender>) {
    val player = context.source as Player
    val limb = context.limb("limb") { return messages.warn("limb_missing", it) }
    val animation = context.string("animation") { limb.animation(it).orElse(null) ?: return messages.warn("animation_missing", it) }
    val loopType = context.enumOrDefault("loop_type", AnimationIterator.Type.PLAY_ONCE)
    val hide = context.nullable<Boolean>("hide") != false
    limb.getOrCreate(player.wrap(), TrackerModifier.DEFAULT) {
        it.hideOption(if (hide) EntityHideOption.DEFAULT else EntityHideOption.FALSE)
    }.run {
        if (!animate(animation, AnimationModifier(0, 0, loopType), ::close)) close()
    }
}

private fun test(messages: CommandMessages, context: CommandContext<CommandSender>) {
    val model = context.model("model") { return messages.warn("model_missing", it) }
    val animation = context.string("animation") { str -> model.animation(str).orElse(null) ?: return messages.warn("animation_missing", str) }
    val player = playerArgument.getOrNull(context) ?: context.source as? Player ?: return messages.warn("player_missing")
    val location = locationArgument.getOrNull(context) ?: player.location.apply {
        add(Vector(0, 0, 10).rotateAroundY(-Math.toRadians(yaw.toDouble())))
        yaw += 180
    }
    model.create(location.wrap()).run {
        spawn(player.wrap())
        animate(animation, AnimationModifier(0, 0, AnimationIterator.Type.PLAY_ONCE), ::close)
    }
}
