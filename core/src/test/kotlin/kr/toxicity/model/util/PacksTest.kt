/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.BetterModelConfig.PackType
import kr.toxicity.model.api.BetterModelPlatform
import kr.toxicity.model.api.config.DebugConfig
import kr.toxicity.model.api.config.PackConfig
import kr.toxicity.model.api.nms.NMSVersion
import kr.toxicity.model.api.pack.*
import kr.toxicity.model.manager.ModelManagerImpl
import kr.toxicity.model.manager.ReloadPipeline
import org.junit.jupiter.api.io.TempDir
import java.lang.reflect.Proxy
import java.nio.file.Path
import java.security.MessageDigest
import java.util.*
import java.util.zip.ZipFile
import kotlin.io.path.*
import kotlin.test.*

class PacksTest {

    @TempDir
    lateinit var root: Path
    private var output = "pack"

    @BeforeTest
    fun registerPlatform() {
        BetterModel.register(stub(BetterModelPlatform::class.java) as BetterModelPlatform)
    }

    private fun stub(type: Class<*>): Any = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, _ ->
        when (method.name) {
            "namespace" -> "test"
            "version" -> NMSVersion.latest()
            "dataFolder" -> root.resolve("plugin").toFile()
            "buildFolderLocation" -> output
            "pack" -> PackConfig(false)
            "debug" -> DebugConfig.DEFAULT
            "getResource", "cancel" -> null
            else -> stub(method.returnType)
        }
    }

    @AfterTest
    fun close() = ModelManagerImpl.end()

    private fun generate(type: PackType, vararg files: Pair<String, String>): PackResult {
        val zipper = PackZipper.zipper()
        for ((path, text) in files) zipper.assets().add(path) { text.toByteArray() }
        return ReloadPipeline(emptyList()).use { type.toGenerator().create(zipper, it) }
    }

    @Test
    fun repairsExternalChangesAndRemovesStalePaths() {
        val file = root.resolve("pack/sub/a")
        fun build() = generate(PackType.FOLDER, "sub/a" to "ab").changed()
        assertTrue(build())
        assertFalse(build())
        val time = file.getLastModifiedTime()
        file.writeText("ba")
        file.setLastModifiedTime(time)
        assertTrue(build())
        assertEquals("ab", file.readText())
        file.deleteExisting()
        assertTrue(build())
        file.resolveSibling("extra").writeText("stale")
        assertTrue(build())
        assertFalse(file.resolveSibling("extra").exists())
        assertTrue(generate(PackType.FOLDER, "b" to "ab").changed())
        assertFalse(file.parent.exists())
        assertEquals("ab", root.resolve("pack/b").readText())
    }

    @Test
    fun reconcilesAfterCacheLossAndPartialFolderOutput() {
        fun build() = generate(PackType.FOLDER, "a" to "first", "sub/b" to "second")
        assertTrue(build().changed())
        FolderGenerator.clear()
        assertFalse(build().changed())
        val folder = root.resolve("pack")
        folder.resolve("a").writeText("partial")
        folder.resolve("sub/b").deleteExisting()
        FolderGenerator.clear()
        assertTrue(build().changed())
        assertEquals("first", folder.resolve("a").readText())
        assertEquals("second", folder.resolve("sub/b").readText())
        assertFalse(build().changed())
        assertFails { generate(PackType.FOLDER, "../outside" to "invalid") }
        assertFalse(root.resolve("outside").exists())
        assertFalse(build().changed())
    }

    @Test
    fun separatesDestinationsAndFileBoundariesAndRepairsBrokenArchive() {
        fun zip() = generate(PackType.ZIP, "a" to "ab", "aa" to "c")
        val first = zip()
        assertTrue(first.changed())
        assertFalse(zip().changed())
        assertTrue(generate(PackType.FOLDER, "a" to "ab", "aa" to "c").changed())
        val split = generate(PackType.ZIP, "a" to "a", "aa" to "bc")
        assertEquals(first.hash(), split.hash())
        assertTrue(split.changed())
        output = "other"
        assertTrue(zip().changed())
        output = "pack"
        assertTrue(zip().changed())
        val archive = root.resolve("pack.zip")
        val time = archive.getLastModifiedTime()
        archive.writeBytes(archive.readBytes().also { it[0] = 0 })
        archive.setLastModifiedTime(time)
        assertTrue(zip().changed())
        ZipFile(archive.toFile()).use {
            assertEquals("ab", it.getInputStream(it.getEntry("a")).reader().readText())
        }
        assertFalse(zip().changed())
        root.resolve("plugin/.cache").listDirectoryEntries().forEach { it.deleteExisting() }
        assertTrue(zip().changed())
        assertTrue(generate(PackType.ZIP, "a" to "ab", "ab" to "c").changed())
    }

    @Test
    fun retriesAfterOutputFailure() {
        val target = root.resolve("pack.zip")
        target.createDirectory()
        assertFails { generate(PackType.ZIP) }
        target.deleteExisting()
        target.createFile()
        assertTrue(generate(PackType.ZIP).changed())
        assertFalse(generate(PackType.ZIP).changed())
        val before = target.readBytes()
        assertFails { generate(PackType.ZIP, "pack.mcmeta" to "duplicate") }
        assertContentEquals(before, target.readBytes())
        assertFalse(generate(PackType.ZIP).changed())
    }

    @Test
    fun cachesOnlyTheFrozenHash() {
        val result = PackResult(PackMeta.builder().build(), null)
        val empty = result.hash()
        result.set(null, PackByte(PackPath("a"), byteArrayOf(1)))
        result.freeze()
        assertNotEquals(empty, result.hash())
        assertSame(result.hash(), result.hash())
    }

    @Test
    fun preservesOverlayViewsAndLegacyContentHash() {
        val overlay = PackOverlay("extra", Optional.of(PackMeta.VersionRange(1, 2))) { true }
        for (type in PackType.entries) {
            val zipper = PackZipper.zipper()
            zipper.overlay(overlay).add("file") { byteArrayOf(42) }
            zipper.overlay(overlay).add("file") { error("duplicate") }
            val result = ReloadPipeline(emptyList()).use { type.toGenerator().create(zipper, it) }
            val item = result.overlays(overlay).single()
            assertEquals("test_extra/file", item.path.path)
            assertEquals("test_extra", result.meta().overlays?.entries?.single()?.directory)
            assertEquals(type != PackType.NONE, result.changed())
            when (type) {
                PackType.FOLDER -> {
                    val directory = assertNotNull(result.directory())
                    assertContentEquals(item.bytes, directory.resolve(item.path.path).readBytes())
                }
                PackType.ZIP -> ZipFile(result.directory()).use {
                    assertContentEquals(item.bytes, it.getInputStream(it.getEntry(item.path.path)).readBytes())
                }
                PackType.NONE -> assertNull(result.directory())
            }
            val digest = MessageDigest.getInstance("SHA-256")
            result.stream().forEach { digest.update(it.bytes) }
            assertEquals(UUID.nameUUIDFromBytes(digest.digest()), result.hash())
            assertFailsWith<IllegalStateException> { result.set(null, item) }
        }
    }
}
