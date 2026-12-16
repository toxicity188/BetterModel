/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.manager.playermodel

import io.github.toxicity188.playermodel.PlayerModel
import io.github.toxicity188.playermodel.model.RotationMode
import io.github.toxicity188.playermodel.vanilla.VanillaAssets
import kr.toxicity.model.api.data.blueprint.BlueprintRotationMode
import kr.toxicity.model.api.pack.PackObfuscator
import kr.toxicity.model.api.pack.PackZipper
import kr.toxicity.model.util.*
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.BasicFileAttributes
import java.nio.file.attribute.FileTime
import java.security.MessageDigest
import java.util.HexFormat

internal class PlayerModelAdapter private constructor(
    private val inputs: Inputs,
    val model: PlayerModel
) {
    private data class Inputs(
        val namespace: String,
        val root: String,
        val obfuscate: Boolean,
        val rotation: RotationMode,
        val version: String,
        val armor: File?,
        val client: Client?,
        val overrides: Map<String, String>?,
        val contributions: Map<String, String>
    )

    private data class Client(
        val key: Any?,
        val size: Long,
        val modified: FileTime
    )

    companion object {
        fun load(zipper: PackZipper, previous: PlayerModelAdapter?): PlayerModelAdapter {
            val assets = zipper.assets()
            val version = PLATFORM.version()
            val pack = CONFIG.pack()
            val target = version.toString().removeSuffix(".0")
            val armor = if (CONFIG.module().playerArmor) DATA_FOLDER.getOrCreateDirectory("armors") else null
            armor?.getOrCreateDirectory("assets")
            val jar = armor?.let { DATA_FOLDER.getOrCreateDirectory(".cache").toPath().resolve("$target.jar") }
            val vanilla = jar?.let {
                if (Files.isRegularFile(it)) VanillaAssets.fromJar(target, it) else runCatching {
                    VanillaAssets.download(target, it.parent)
                }.handleFailure { "Unable to download Minecraft $target equipment." }.getOrNull()
            }
            val client = if (vanilla == null) null else {
                val attr = Files.readAttributes(jar, BasicFileAttributes::class.java)
                Client(attr.fileKey(), attr.size(), attr.lastModifiedTime())
            }
            val external = ArmorInputs()
            val inputs = Inputs(
                CONFIG.namespace(),
                assets.obfuscate("player_limb"),
                pack.useObfuscation(),
                if (pack.rotationMode.resolve(version) == BlueprintRotationMode.FREE) RotationMode.FREE else RotationMode.LEGACY,
                target,
                armor,
                client,
                if (armor == null) emptyMap() else armor.fingerprints(),
                if (armor == null) emptyMap() else external.collect()
            )
            val snapshot = previous?.takeIf { inputs.overrides != null && it.inputs == inputs }
                ?: PlayerModelAdapter(inputs, inputs.compile(vanilla, external))
            snapshot.model.resources().forEach { resource ->
                assets.add(resource.path(), resource.size().toLong(), resource::bytes)
            }
            return snapshot
        }

        private fun Inputs.compile(vanilla: VanillaAssets?, external: ArmorInputs): PlayerModel {
            val names = PackObfuscator.order()
            val builder = PlayerModel.builder()
                .namespace(namespace)
                .rotationMode(rotation)
                .naming { "$root/${names.obfuscate(it)}" }
            if (armor != null) {
                builder.equipmentDirectory(armor.toPath())
                vanilla.withOverrides(armor, version, external)?.let { builder.vanillaAssets(it) }
                external.applyTo(builder)
            }
            return builder.build()
        }
    }
}

private fun File.fingerprints(): Map<String, String>? {
    val digest = MessageDigest.getInstance("SHA-256")
    val hashes = addressingMapOf<String, String>()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    Files.find(toPath(), Int.MAX_VALUE, { path, attributes ->
        attributes.isSymbolicLink || attributes.isRegularFile && (
            path.toString().endsWith(".bbmodel") || path.toString().endsWith(".png", ignoreCase = true)
        )
    }).use { paths ->
        for (path in paths) {
            if (Files.isSymbolicLink(path)) return null
            Files.newInputStream(path).use { stream ->
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            hashes[path.toString()] = HexFormat.of().formatHex(digest.digest())
        }
    }
    return hashes
}

private fun VanillaAssets?.withOverrides(folder: File, version: String, external: ArmorInputs): VanillaAssets? {
    if (this == null && external.fileCount == 0) return null
    val armor = folder.resolve("armors").subFiles()
    val trims = folder.resolve("armor_trims").subFiles()
    val palettes = folder.resolve("palettes").subFiles()
    if (armor.isEmpty() && trims.isEmpty() && palettes.isEmpty() && external.fileCount == 0) return this

    val files = this?.copyFiles() ?: sequencedAddressingMapOf<String, ByteArray>(
        external.fileCount + 2 * (armor.size + trims.size) + palettes.size
    )
    val textures = "assets/minecraft/textures"
    fun File.overlay(path: String) {
        if (isFile) files["$textures/$path"] = readBytes()
    }

    fun File.layers(path: String) {
        resolve("armor.png").overlay("$path/humanoid/$name.png")
        resolve("leggings.png").overlay("$path/humanoid_leggings/$name.png")
    }

    armor.forEach { it.layers("entity/equipment") }
    trims.forEach { it.layers("trims/entity") }
    val palette = if ("$textures/palettes/trim_base.png" in files) "palettes/trim" else "trims/color_palettes"
    palettes.filter { it.extension == "png" }.forEach { it.overlay("$palette/${it.name}") }
    external.merge(files)
    return VanillaAssets.of(version, files)
}
