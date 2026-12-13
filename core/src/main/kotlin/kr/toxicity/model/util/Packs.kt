/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import kr.toxicity.model.api.BetterModelConfig
import kr.toxicity.model.api.BetterModelConfig.PackType.*
import kr.toxicity.model.api.pack.*
import kr.toxicity.model.manager.ReloadPipeline
import net.kyori.adventure.text.format.NamedTextColor
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.*
import java.nio.file.StandardWatchEventKinds.*
import java.nio.file.attribute.BasicFileAttributes
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.io.path.visitFileTree

fun BetterModelConfig.PackType.toGenerator() = when (this) {
    FOLDER -> FolderGenerator()
    ZIP -> ZipGenerator()
    NONE -> NoneGenerator()
}

interface PackGenerator {
    val exists: Boolean
    fun create(zipper: PackZipper, pipeline: ReloadPipeline): PackResult
    fun hashChanged(result: PackResult): Boolean = true
}

private fun sha256() = MessageDigest.getInstance("SHA-256")

private fun MessageDigest.updateField(bytes: ByteArray) {
    for (shift in 24 downTo 0 step 8) update((bytes.size ushr shift).toByte())
    update(bytes)
}

// Keep the public content-only UUID independent of output identity.
private inline fun PackResult.forEachFile(action: (ByteArray, PackByte) -> Unit) {
    for (overlay in overlayKeys()) {
        val name = overlay.packName().toByteArray()
        for (file in overlays(overlay)) action(name, file)
    }
    val base = byteArrayOf(-1)
    for (file in assets()) action(base, file)
}

private class FolderEntry(val path: Path, val hash: ByteArray)

private class FolderManifest(
    private val root: Path,
    val files: Map<String, FolderEntry>,
    private val watcher: WatchService,
    directories: Set<Path>
) : AutoCloseable {
    private val rootKey = Files.readAttributes(root, BasicFileAttributes::class.java).fileKey()
    private val keys = directories.map { it.register(watcher, ENTRY_CREATE, ENTRY_MODIFY, ENTRY_DELETE) }

    fun valid(path: Path): Boolean {
        if (root != path || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) return false
        if (rootKey != Files.readAttributes(root, BasicFileAttributes::class.java).fileKey()) return false
        if (keys.any { !it.isValid }) return false

        while (true) {
            val key = watcher.poll() ?: return true
            if (key.pollEvents().any { !key.isDirectoryUpdate(it) }) {
                key.cancel()
                return false
            }
            if (!key.reset()) return false
        }
    }

    // Windows can report a parent directory modification after its children were written.
    private fun WatchKey.isDirectoryUpdate(event: WatchEvent<*>): Boolean {
        if (event.kind() != ENTRY_MODIFY) return false
        val target = (watchable() as Path).resolve(event.context() as Path)
        return keys.any { it.watchable() == target }
    }

    override fun close() = watcher.close()
}

class FolderGenerator : PackGenerator {
    private val file = File(DATA_FOLDER.parent, CONFIG.buildFolderLocation())
    private val root = file.toPath().toAbsolutePath().normalize()
    override val exists: Boolean get() = Files.isDirectory(root)

    companion object {
        private var manifest: FolderManifest? = null

        internal fun clear() {
            val previous = manifest
            manifest = null
            previous?.close()
        }
    }

    private fun previousFiles() = manifest?.takeIf { it.valid(root) }?.files

    override fun hashChanged(result: PackResult): Boolean {
        val previous = previousFiles() ?: return true
        return FolderUpdate(result, previous).needsUpdate
    }

    override fun create(zipper: PackZipper, pipeline: ReloadPipeline): PackResult {
        val result = zipper.writeToResult(pipeline, file)
        val changed = FolderUpdate(result, previousFiles()).write(pipeline)
        return result.apply { freeze(changed) }
    }

    private inner class FolderUpdate(
        result: PackResult,
        private val previous: Map<String, FolderEntry>?
    ) {
        private val files = HashMap.newHashMap<String, FolderEntry>(result.size())
        private val pending = ArrayList<PackByte>()
        private val directories = hashSetOf(root)
        private val existing = HashMap<Path, Long>()
        private val changed = AtomicBoolean()

        init {
            val digest = sha256()
            result.forEachFile { overlay, item ->
                val name = item.path.path
                val old = previous?.get(name)
                digest.updateField(overlay)
                val hash = digest.digest(item.bytes)
                val entry = if (old != null && hash.contentEquals(old.hash)) old else {
                    val path = old?.path ?: root.resolve(name).normalize()
                    require(path.startsWith(root) && path != root) { "Invalid pack path: $name" }
                    pending.add(item)
                    FolderEntry(path, hash)
                }
                require(files.put(name, entry) == null) { "Duplicate pack path: $name" }
            }
        }

        val needsUpdate = pending.isNotEmpty() || files.size != previous?.size

        fun write(pipeline: ReloadPipeline): Boolean {
            if (!needsUpdate) return false
            clear()
            prepareDirectories()
            pipeline.forEachIndex(pending.size) { writeFile(pending[it]) }
            watch()
            return changed.get()
        }

        private fun writeFile(item: PackByte) {
            val path = files.getValue(item.path.path).path
            if (existing[path] == item.length() && Files.readAllBytes(path).contentEquals(item.bytes)) return
            Files.write(path, item.bytes)
            changed.set(true)
        }

        private fun prepareDirectories() {
            for (entry in files.values) {
                var parent = entry.path.parent
                while (directories.add(parent)) parent = parent.parent
            }
            if (previous?.keys == files.keys) return

            val targets = files.values.associateBy { it.path }
            require(targets.size == files.size && targets.keys.none { it in directories }) { "Conflicting pack paths" }
            if (previous == null || !files.keys.containsAll(previous.keys)) reconcile(targets)
            for (directory in directories) Files.createDirectories(directory)
        }

        private fun reconcile(targets: Map<Path, FolderEntry>) {
            if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) return
            root.visitFileTree {
                onVisitFile { path, attrs ->
                    require(path != root) { "Expected a pack directory: $root" }
                    // Match the spelling too on case-insensitive file systems.
                    val target = targets[path]?.path
                    if (attrs.isRegularFile && target != null && target.toString() == path.toString()) {
                        existing[path] = attrs.size()
                    } else delete(path)
                    FileVisitResult.CONTINUE
                }
                onPostVisitDirectory { dir, error ->
                    if (error != null) throw error
                    if (dir !in directories) delete(dir)
                    FileVisitResult.CONTINUE
                }
            }
        }

        private fun delete(path: Path) {
            Files.delete(path)
            changed.set(true)
        }

        private fun watch() {
            var watcher: WatchService? = null
            try {
                watcher = root.fileSystem.newWatchService()
                manifest = FolderManifest(root, files, watcher, directories)
                watcher = null
            } catch (_: IOException) {
                // Compare files on the next reload if registration fails.
            } catch (_: UnsupportedOperationException) {
                // The file system does not support change notifications.
            } finally {
                watcher?.close()
            }
        }
    }
}

class ZipGenerator : PackGenerator {
    private val file = File(DATA_FOLDER.parent, "${CONFIG.buildFolderLocation()}.zip")
    private val path = file.toPath().toAbsolutePath().normalize()
    private val cache = DATA_FOLDER.toPath().resolve(".cache")
        .resolve("zip-${UUID.nameUUIDFromBytes(path.toString().toByteArray())}")
    override val exists: Boolean get() = Files.isRegularFile(path)

    override fun create(zipper: PackZipper, pipeline: ReloadPipeline): PackResult {
        val result = zipper.writeToResult(pipeline, file)
        val hash = fingerprint(result)
        if (!archiveChanged(hash)) return result.apply { freeze() }

        val archiveHash = writeArchive(result)
        Files.createDirectories(cache.parent)
        Files.write(cache, hash + archiveHash)
        return result.apply { freeze(true) }
    }

    private fun fingerprint(result: PackResult): ByteArray {
        val digest = sha256()
        result.forEachFile { overlay, item ->
            digest.updateField(overlay)
            digest.updateField(item.path.path.toByteArray())
            digest.updateField(item.bytes)
        }
        return digest.digest()
    }

    override fun hashChanged(result: PackResult) = archiveChanged(fingerprint(result))

    // Cache the input fingerprint followed by the digest of the published ZIP.
    private fun archiveChanged(hash: ByteArray): Boolean {
        if (!exists || !Files.isRegularFile(cache) || Files.size(cache) != hash.size * 2L) return true
        val saved = Files.readAllBytes(cache)
        if (!saved.copyOf(hash.size).contentEquals(hash)) return true

        val digest = sha256()
        DigestInputStream(Files.newInputStream(path), digest).use { it.transferTo(OutputStream.nullOutputStream()) }
        return !saved.contentEquals(hash + digest.digest())
    }

    private fun writeArchive(result: PackResult): ByteArray {
        Files.createDirectories(path.parent)
        val temp = Files.createTempFile(path.parent, ".bettermodel-", ".zip")
        try {
            val digest = sha256()
            val output = DigestOutputStream(Files.newOutputStream(temp), digest)
            ZipOutputStream(output.buffered()).use { zip ->
                zip.setLevel(Deflater.BEST_SPEED)
                zip.setComment("BetterModel's generated resource pack.")
                result.stream().forEach { item ->
                    zip.putNextEntry(ZipEntry(item.path.path))
                    zip.write(item.bytes)
                    zip.closeEntry()
                }
            }
            replaceArchive(temp)
            return digest.digest()
        } finally {
            Files.deleteIfExists(temp)
        }
    }

    private fun replaceArchive(temp: Path) {
        try {
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING)
        }
    }
}

class NoneGenerator : PackGenerator {
    override val exists: Boolean = false
    override fun create(zipper: PackZipper, pipeline: ReloadPipeline): PackResult =
        zipper.writeToResult(pipeline).apply { freeze() }
}

fun PackZipper.writeToResult(pipeline: ReloadPipeline, dir: File? = null): PackResult {
    val build = build()
    val result = PackResult(build.meta(), dir)
    val resources = build.resources()
    val bytes = arrayOfNulls<PackByte>(resources.size)
    pipeline.forEachIndex(resources.size) { i ->
        val resource = resources[i]
        val path = resource.path()
        bytes[i] = PackByte(path, resource.get())
        val index = pipeline.progress(path.name())
        debugPack {
            componentOf(
                "This file was successfully generated: ".toComponent(),
                path.path.toComponent(NamedTextColor.GREEN),
                " ($index/${pipeline.goal})".toComponent(NamedTextColor.DARK_GRAY)
            )
        }
    }
    for (i in resources.indices) result[resources[i].overlay()] = checkNotNull(bytes[i])
    return result
}
