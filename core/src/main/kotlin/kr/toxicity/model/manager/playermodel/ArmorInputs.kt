/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.manager.playermodel

import io.github.toxicity188.playermodel.PlayerModel
import io.github.toxicity188.playermodel.pack.ResourceKey
import kr.toxicity.model.api.armor.EquipmentSlot
import kr.toxicity.model.api.event.ArmorAssetsEvent
import kr.toxicity.model.util.addressingMapOf
import kr.toxicity.model.util.addressingSetOf
import kr.toxicity.model.util.callEvent
import kr.toxicity.model.util.sequencedAddressingMapOf
import java.security.MessageDigest
import java.util.HexFormat
import io.github.toxicity188.playermodel.equipment.EquipmentSlot as ModelSlot

internal class ArmorInputs : ArmorAssetsEvent {
    private val files = sequencedAddressingMapOf<String, ByteArray>()
    private val replacements = addressingSetOf<String>()
    private val registrations = sequencedAddressingMapOf<String, PlayerModel.Builder.() -> Unit>()
    private val hashes = addressingMapOf<String, String>()
    private var collecting = false
    val fileCount get() = files.size

    fun collect(): Map<String, String> {
        collecting = true
        try {
            callEvent<ArmorAssetsEvent> { this }
        } finally {
            collecting = false
        }
        return hashes
    }

    fun applyTo(builder: PlayerModel.Builder) {
        registrations.values.forEach { register -> builder.register() }
    }

    fun merge(target: MutableMap<String, ByteArray>) {
        files.forEach { [path, bytes] ->
            require(path in replacements || path !in target) { "Duplicate vanilla armor file $path" }
            target[path] = bytes
        }
    }

    override fun vanilla(files: Map<String, ByteArray>, overwrite: Boolean) {
        check(collecting)
        files.forEach { [path, bytes] ->
            ResourceKey.of("asset", path)
            require(path.startsWith("assets/")) { "Invalid armor path $path" }
            require(overwrite || path !in this.files) { "Duplicate vanilla armor file $path" }
            validate(path, bytes)
        }
        files.forEach { [path, bytes] ->
            val copy = bytes.copyOf()
            this.files[path] = copy
            if (overwrite) replacements.add(path)
            hashes[path] = "$overwrite:${copy.hash()}"
        }
    }

    override fun equipment(asset: String, model: ByteArray, overwrite: Boolean) {
        val id = ResourceKey.parse(asset)
        register("model $id", model, overwrite) { equipment(id, it) }
    }

    override fun texture(asset: String, slot: EquipmentSlot, variant: String, binding: Int, png: ByteArray, overwrite: Boolean) {
        val id = ResourceKey.parse(asset)
        val name = ResourceKey.parse(variant)
        require(binding >= 0)
        register("texture $id $slot $name $binding", png, overwrite) {
            texture(id, ModelSlot.valueOf(slot.name), name, binding, it)
        }
    }

    override fun trimTexture(asset: String, slot: EquipmentSlot, pattern: String, binding: Int, png: ByteArray, overwrite: Boolean) {
        val id = ResourceKey.parse(asset)
        val name = ResourceKey.parse(pattern)
        require(binding >= 0)
        register("trim $id $slot $name $binding", png, overwrite) {
            trimTexture(id, ModelSlot.valueOf(slot.name), name, binding, it)
        }
    }

    override fun trimPalette(material: String, colors: List<Int>, overwrite: Boolean) {
        val id = ResourceKey.parse(material)
        val key = "palette $id"
        check(collecting)
        require(overwrite || key !in registrations) { "Duplicate armor $key" }
        val copy = colors.toList()
        require(copy.size == 8 && copy.all { it in 0..0xFFFFFF }) { "Expected eight RGB colors for $id" }
        hashes[key] = copy.toString()
        registrations[key] = { trimPalette(id, copy) }
    }

    private fun register(key: String, bytes: ByteArray, overwrite: Boolean, apply: PlayerModel.Builder.(ByteArray) -> Unit) {
        check(collecting)
        require(overwrite || key !in registrations) { "Duplicate armor $key" }
        validate(key, bytes)
        val copy = bytes.copyOf()
        hashes[key] = copy.hash()
        registrations[key] = { apply(copy) }
    }

    private fun validate(key: String, bytes: ByteArray) {
        require(bytes.size in 1..(8 shl 20)) { "Invalid size for armor $key" }
    }

    private fun ByteArray.hash() = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(this))
}
