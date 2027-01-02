/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.manager

import io.github.toxicity188.playermodel.model.ModelData
import io.github.toxicity188.playermodel.pack.ResourceKey
import kr.toxicity.model.BetterModelEventBusImpl
import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.BetterModelPlatform
import kr.toxicity.model.api.armor.ArmorItem
import kr.toxicity.model.api.armor.ArmorItemProvider
import kr.toxicity.model.api.armor.EquipmentSlot
import kr.toxicity.model.api.bone.BoneRenderContext
import kr.toxicity.model.api.bone.BoneTag
import kr.toxicity.model.api.config.DebugConfig
import kr.toxicity.model.api.config.ModuleConfig
import kr.toxicity.model.api.config.PackConfig
import kr.toxicity.model.api.data.renderer.RenderSource
import kr.toxicity.model.api.entity.BasePlayer
import kr.toxicity.model.api.event.ArmorAssetsEvent
import kr.toxicity.model.api.event.ModelEventApplication
import kr.toxicity.model.api.nms.NMSVersion
import kr.toxicity.model.api.pack.PackZipper
import kr.toxicity.model.api.platform.PlatformItemStack
import kr.toxicity.model.api.player.PlayerLimb
import kr.toxicity.model.api.player.PlayerSkinParts
import kr.toxicity.model.api.profile.ModelProfile
import kr.toxicity.model.api.profile.ModelProfileInfo
import kr.toxicity.model.api.profile.ModelProfileSkin
import kr.toxicity.model.api.util.TransformedItemStack
import kr.toxicity.model.api.version.MinecraftVersion
import org.junit.jupiter.api.io.TempDir
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.reflect.Proxy
import java.nio.file.Files
import java.util.Base64
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.imageio.ImageIO
import kotlin.test.*

class PlayerSkinTest {
    @TempDir
    lateinit var folder: File
    private var modules = ModuleConfig.DEFAULT
    private var obfuscate = false
    private var parts = PlayerSkinParts.DEFAULT
    private val armor = mutableMapOf<String, ArmorItem>()
    private val created = mutableListOf<ModelData>()
    private val bus = BetterModelEventBusImpl()
    private val owner = ModelEventApplication { true }
    private var playerId = UUID.randomUUID()
    private val warnings = mutableListOf<String>()
    private val reads = mutableListOf<String>()

    @AfterTest
    fun cleanup() {
        SkinManagerImpl.end()
    }

    @Suppress("UNCHECKED_CAST")
    private fun stub(type: Class<*>): Any = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
        when (method.name) {
            "version" -> if (method.returnType == MinecraftVersion::class.java) MinecraftVersion.V26_3 else NMSVersion.latest()
            "namespace" -> "test"
            "dataFolder" -> folder
            "module" -> modules
            "pack" -> PackConfig(obfuscate)
            "eventBus" -> bus
            "uuid" -> playerId
            "debug" -> DebugConfig.DEFAULT
            "warn" -> {
                warnings += (args[0] as Array<*>).joinToString()
                null
            }
            "skinParts" -> parts
            "helmet", "chestplate", "leggings", "boots" -> {
                reads += method.name
                armor[method.name]
            }
            "getResource", "cancel" -> null
            "createSkinItem" -> {
                created += ModelData(
                    ResourceKey.parse(args[0] as String),
                    args[3] as List<String>,
                    args[4] as List<Int>,
                    args[1] as List<Float>,
                    args[2] as List<Boolean>
                )
                TransformedItemStack.of(stub(PlatformItemStack::class.java) as PlatformItemStack)
            }
            else -> stub(method.returnType)
        }
    }

    private fun reload(zipper: PackZipper = PackZipper.zipper()): Set<String> {
        ReloadPipeline(emptyList()).use { SkinManagerImpl.reload(it, zipper) }
        return zipper.build().resources().mapTo(mutableSetOf()) { it.path().path() }
    }

    private fun writeEquipment() {
        val palette = BufferedImage(8, 1, BufferedImage.TYPE_INT_ARGB)
        for (i in 0..7) palette.setRGB(i, 0, 0xFF000001.toInt() + i)
        val jar = folder.resolve(".cache/26.3.jar")
        jar.parentFile.mkdirs()
        ZipOutputStream(jar.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("assets/test/equipment/suit.json"))
            val layer = """[{"texture":"test:suit","dyeable":{"color_when_undyed":1}}]"""
            zip.write("""{"layers":{"humanoid":$layer,"humanoid_leggings":$layer}}""".toByteArray())
            for (kind in listOf("humanoid", "humanoid_leggings")) {
                zip.putNextEntry(ZipEntry("assets/test/textures/entity/equipment/$kind/suit.png"))
                ImageIO.write(palette, "png", zip)
            }
        }
        fun writeOverride(path: String) {
            val file = folder.resolve("armors/$path")
            file.parentFile.mkdirs()
            ImageIO.write(palette, "png", file)
        }
        writeOverride("palettes/blue.png")
        writeOverride("armor_trims/border/armor.png")
    }

    @BeforeTest
    fun setup() {
        BetterModel.register(stub(BetterModelPlatform::class.java) as BetterModelPlatform)
        writeEquipment()
    }

    private fun context(): BoneRenderContext {
        val image = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB)
        for (y in 0..63) for (x in 0..63) image.setRGB(x, y, 0xFF123456.toInt())
        val profile = ModelProfile.of(ModelProfileInfo.UNKNOWN, ModelProfileSkin(null, null, true, ""))
        val skin = SkinManagerImpl.SkinDataImpl(profile, image, image)
        return BoneRenderContext(RenderSource.DelegatedPlayer(stub(BasePlayer::class.java) as BasePlayer), skin)
    }

    private fun BoneRenderContext.render(limb: PlayerLimb): ModelData {
        created.clear()
        limb.apply(this, TransformedItemStack.empty())
        return created.single()
    }

    private fun png(color: Int): ByteArray {
        val image = BufferedImage(8, 4, BufferedImage.TYPE_INT_ARGB)
        image.setRGB(0, 0, color)
        return ByteArrayOutputStream().use {
            ImageIO.write(image, "png", it)
            it.toByteArray()
        }
    }

    private fun helmet(): ByteArray {
        val texture = Base64.getEncoder().encodeToString(png(-1))
        val slot = UUID.randomUUID()
        val limb = UUID.randomUUID()
        val cube = UUID.randomUUID()
        return """
            {
              "meta":{"format_version":"5.0"},
              "resolution":{"width":8,"height":4},
              "textures":[{"source":"data:image/png;base64,$texture"}],
              "elements":[{"uuid":"$cube","from":[0,22,0],"to":[2,24,2],"faces":{"north":{"texture":0,"uv":[0,0,2,2]}}}],
              "groups":[{"uuid":"$slot","name":"helmet"},{"uuid":"$limb","name":"head"}],
              "outliner":[{"uuid":"$slot","children":[{"uuid":"$limb","children":["$cube"]}]}]
            }
        """.trimIndent().toByteArray()
    }

    @Test
    fun externalAssetsAreCollectedBeforeCompilationAndReplacedOnReload() {
        val context = context()
        val model = helmet()
        val colors = (11..18).toMutableList()
        var calls = 0
        val listener = bus.subscribe(owner, ArmorAssetsEvent::class.java) { event ->
            calls++
            assertTrue(folder.resolve("armors/assets").isDirectory)
            assertTrue(folder.resolve("armors/palettes/blue.png").isFile)
            event.vanilla(
                mapOf(
                    "assets/other/equipment/suit.json" to
                        """{"layers":{"humanoid":[{"texture":"other:suit","dyeable":{}}]}}""".toByteArray(),
                    "assets/other/textures/entity/equipment/humanoid/suit.png" to png(-1)
                ),
                false
            )
            event.equipment("other:crown", model, false)
            event.texture("other:suit", EquipmentSlot.FEET, "other:night", 0, png(-2), false)
            event.trimTexture("other:suit", EquipmentSlot.FEET, "other:edge", 0, png(-1), false)
            event.trimPalette("other:blue", colors, false)
        }
        armor["leggings"] = ArmorItem(0x123456, "test:suit", null, null)
        SkinManagerImpl.addArmorProvider { player, slot ->
            assertEquals(playerId, player.uuid())
            when (slot) {
                EquipmentSlot.HEAD -> ArmorItem(null, "other:crown", null, null)
                EquipmentSlot.FEET -> ArmorItem(0x654321, "other:suit", "other:edge", "other:blue", "other:night")
                else -> null
            }
        }
        val paths = reload()
        assertEquals(listOf("other:crown"), context.render(PlayerLimb.HEAD).strings())
        val both = context.render(PlayerLimb.LEFT_FORELEG)
        assertEquals(listOf("test:suit", "", "", "other:suit", "other:edge", "other:night"), both.strings())
        assertEquals(listOf(true, true, true, true), both.flags())
        assertEquals(0x123456, both.colors()[0])
        assertEquals(0x654321, both.colors()[9])
        assertEquals(colors, both.colors().subList(10, 18))
        assertEquals(paths, reload())
        assertSame(both.colors(), context.render(PlayerLimb.LEFT_FORELEG).colors())
        colors[0] = 42
        reload()
        assertEquals(42, context.render(PlayerLimb.LEFT_FORELEG).colors()[10])
        assertEquals(3, calls)
        listener.unregister()
        reload()
        assertTrue(context.render(PlayerLimb.HEAD).strings().isEmpty())
        assertEquals(listOf("test:suit"), context.render(PlayerLimb.LEFT_FORELEG).strings())
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun duplicateAssetsAndInvalidFilesDoNotReplaceThePublishedModel() {
        val context = context()
        val path = "assets/test/equipment/suit.json"
        val json = """{"layers":{"humanoid":[{"texture":"test:suit"}]}}""".toByteArray()
        val model = helmet()
        val listener = bus.subscribe(owner, ArmorAssetsEvent::class.java) { event ->
            event.equipment("crown", byteArrayOf(1), false)
            assertFailsWith<IllegalArgumentException> { event.equipment("minecraft:crown", model, false) }
            event.equipment("minecraft:crown", model, true)
            event.vanilla(mapOf(path to json), true)
            assertFailsWith<IllegalArgumentException> { event.vanilla(mapOf(path to json), false) }
            assertFailsWith<IllegalArgumentException> { event.equipment("test:../bad", model, false) }
            assertFailsWith<IllegalArgumentException> { event.trimPalette("test:bad", listOf(1), false) }
            model.fill(0)
        }
        reload()
        assertTrue(warnings.isEmpty())
        armor["helmet"] = ArmorItem(null, "minecraft:crown", null, null)
        val head = context.render(PlayerLimb.HEAD)
        assertEquals(listOf("crown"), head.strings())
        listener.unregister()
        val duplicate = bus.subscribe(owner, ArmorAssetsEvent::class.java) { it.vanilla(mapOf(path to json), false) }
        assertFailsWith<IllegalArgumentException> { reload() }
        duplicate.unregister()
        bus.subscribe(owner, ArmorAssetsEvent::class.java) {
            it.vanilla(mapOf(path to """{"layers":{"humanoid":[{"texture":"bad:missing"}]}}""".toByteArray()), true)
        }
        assertFailsWith<IllegalArgumentException> { reload() }
        assertSame(head.colors(), context.render(PlayerLimb.HEAD).colors())
    }

    @Test
    fun providersResolveSlotsInOrderAndDelegateToNms() {
        reload()
        val context = context()
        armor["helmet"] = ArmorItem(1, "test:suit", null, null)
        armor["boots"] = ArmorItem(2, "test:suit", null, null)
        context.render(PlayerLimb.HEAD)
        reads.clear()
        var enabled = true
        val provider = ArmorItemProvider.of({ enabled }) { _, slot ->
            when (slot) {
                EquipmentSlot.HEAD -> ArmorItem(3, "test:suit", null, null)
                EquipmentSlot.FEET -> ArmorItem.EMPTY
                EquipmentSlot.LEGS -> error("failed leggings")
                else -> null
            }
        }
        val first = SkinManagerImpl.addArmorProvider(provider)
        val second = SkinManagerImpl.addArmorProvider { _, slot ->
            when (slot) {
                EquipmentSlot.HEAD -> ArmorItem(4, "test:suit", null, null)
                EquipmentSlot.LEGS -> ArmorItem(5, "test:suit", null, null)
                else -> null
            }
        }
        assertEquals(3, context.render(PlayerLimb.HEAD).colors()[0])
        val foot = context.render(PlayerLimb.LEFT_FORELEG)
        assertEquals(5, foot.colors()[0])
        assertEquals(listOf("test:suit"), foot.strings())
        assertEquals(listOf("chestplate", "chestplate"), reads)
        assertTrue(warnings.single().contains("failed leggings"))
        armor["chestplate"] = ArmorItem(6, "test:suit", null, null)
        assertEquals(6, context.render(PlayerLimb.CHEST).colors()[0])
        enabled = false
        SkinManagerImpl.invalidateArmor(playerId)
        assertEquals(4, context.render(PlayerLimb.HEAD).colors()[0])
        first.unregister()
        second.unregister()
        second.unregister()
        assertEquals(1, context.render(PlayerLimb.HEAD).colors()[0])
        assertEquals(2, context.render(PlayerLimb.LEFT_FORELEG).colors()[9])
    }

    @Test
    fun duplicateRegistrationsAreIndependentAndChangesInvalidateCachedAnswers() {
        reload()
        val context = context()
        armor["helmet"] = ArmorItem(1, "test:suit", null, null)
        var calls = 0
        val provider = ArmorItemProvider { _, slot ->
            if (slot == EquipmentSlot.HEAD) calls++
            null
        }
        assertTrue(provider.isEnabled)
        val first = SkinManagerImpl.addArmorProvider(provider)
        val second = SkinManagerImpl.addArmorProvider(provider)
        assertEquals(1, context.render(PlayerLimb.HEAD).colors()[0])
        assertEquals(2, calls)

        var tint = 2
        val helmet = SkinManagerImpl.addArmorProvider { _, slot ->
            if (slot == EquipmentSlot.HEAD) ArmorItem(tint, "test:suit", null, null) else null
        }
        assertEquals(2, context.render(PlayerLimb.HEAD).colors()[0])
        assertEquals(4, calls)
        first.unregister()
        first.unregister()
        tint = 3
        assertEquals(3, context.render(PlayerLimb.HEAD).colors()[0])
        assertEquals(5, calls)
        tint = 4
        SkinManagerImpl.invalidateArmor(playerId)
        assertEquals(4, context.render(PlayerLimb.HEAD).colors()[0])
        helmet.unregister()
        assertEquals(1, context.render(PlayerLimb.HEAD).colors()[0])
        assertEquals(7, calls)
        second.unregister()
    }

    @Test
    fun disablingApplicationRemovesProviderAndClearsOtherPlayersAnswers() {
        reload()
        val context = context()
        val firstPlayer = playerId
        var enabled = true
        val application = ModelEventApplication { enabled }
        val provider = ArmorItemProvider.ofApplication(application) { _, _ -> ArmorItem.EMPTY }
        SkinManagerImpl.addArmorProvider(provider)
        SkinManagerImpl.addArmorProvider { _, slot ->
            if (slot == EquipmentSlot.HEAD) ArmorItem(2, "test:suit", null, null) else null
        }
        assertTrue(context.render(PlayerLimb.HEAD).strings().isEmpty())
        enabled = false
        playerId = UUID.randomUUID()
        assertEquals(2, context.render(PlayerLimb.HEAD).colors()[0])
        playerId = firstPlayer
        assertEquals(2, context.render(PlayerLimb.HEAD).colors()[0])
        enabled = true
        SkinManagerImpl.invalidateArmor(playerId)
        assertEquals(2, context.render(PlayerLimb.HEAD).colors()[0])
    }

    @Test
    fun failedLifetimeChecksAreIsolatedAtRegistrationAndRefresh() {
        reload()
        val context = context()
        var failing = true
        val provider = ArmorItemProvider.of({ if (failing) error("failed lifetime") else true }) { _, _ -> ArmorItem.EMPTY }
        val inactive = SkinManagerImpl.addArmorProvider(provider)
        inactive.unregister()
        assertTrue(warnings.single().contains("failed lifetime"))
        failing = false
        SkinManagerImpl.addArmorProvider(provider)
        SkinManagerImpl.addArmorProvider { _, slot ->
            if (slot == EquipmentSlot.HEAD) ArmorItem(2, "test:suit", null, null) else null
        }
        failing = true
        assertEquals(2, context.render(PlayerLimb.HEAD).colors()[0])
        assertEquals(2, warnings.size)
        failing = false
        SkinManagerImpl.invalidateArmor(playerId)
        assertEquals(2, context.render(PlayerLimb.HEAD).colors()[0])
    }

    @Test
    fun failedProviderFallsBackToCurrentNmsEquipmentAndDisabledModulesSkipTheEvent() {
        var events = 0
        bus.subscribe(owner, ArmorAssetsEvent::class.java) { events++ }
        reload()
        val context = context()
        armor["helmet"] = ArmorItem(1, "test:suit", null, null)
        SkinManagerImpl.addArmorProvider(ArmorItemProvider.of({ false }) { _, _ -> ArmorItem.EMPTY })
        val registration = SkinManagerImpl.addArmorProvider { _, slot ->
            if (slot == EquipmentSlot.HEAD) error("failed helmet")
            null
        }
        assertEquals(1, context.render(PlayerLimb.HEAD).colors()[0])
        assertTrue(warnings.single().contains("failed helmet"))
        armor["helmet"] = ArmorItem(2, "test:suit", null, null)
        assertEquals(2, context.render(PlayerLimb.HEAD).colors()[0])
        registration.unregister()
        modules = ModuleConfig(true, true, false)
        reload()
        assertEquals(1, events)
        assertTrue(context.render(PlayerLimb.HEAD).strings().isEmpty())
    }

    @Test
    fun oneItemPerTagAcrossEquipmentAndPackChanges() {
        val resources = reload()
        val context = context()
        val previous = TransformedItemStack.empty()
        fun render(tag: String): TransformedItemStack {
            created.clear()
            val mapper = assertNotNull(BoneTag.REGISTRY.byTagNameOrNull(tag)?.itemMapper())
            assertTrue(mapper.fixed())
            return mapper.apply(context, previous)
        }
        val tags = "ph pra prfa pla plfa phip pw pc prl prfl pll plfl cape".split(" ")
        assertEquals(tags.size, PlayerLimb.entries.size)
        tags.forEachIndexed { index, tag ->
            render(tag)
            val data = created.single()
            val path = if (tag == "cape") "skin/cape" else "limb/${PlayerLimb.entries[index].name.lowercase()}"
            assertEquals("test:player_limb/player/$path", data.itemModel().toString())
            assertTrue("assets/test/items/${data.itemModel().path()}.json" in resources)
            assertEquals(0x123456, data.colors().last())
        }

        render("plfl")
        val bare = created.single()
        armor["leggings"] = ArmorItem(0x112233, "test:suit", null, null)
        armor["boots"] = ArmorItem(0x445566, "test:suit", "minecraft:border", "minecraft:blue")
        render("plfl")
        val both = created.single()
        assertEquals(bare.itemModel(), both.itemModel())
        assertEquals(listOf(true, true, true, true), both.flags())
        assertEquals(listOf("test:suit", "", "", "test:suit", "border"), both.strings())
        assertEquals(0x112233, both.colors()[0])
        assertEquals(0x445566, both.colors()[9])
        assertEquals((1..8).toList(), both.colors().subList(10, 18))
        assertEquals(bare.colors().drop(18), both.colors().drop(18))
        assertEquals(bare.floats(), both.floats())
        render("plfl")
        assertSame(both.colors(), created.single().colors())
        assertEquals(resources, reload())
        render("plfl")
        assertSame(both.colors(), created.single().colors())

        val palette = folder.resolve("armors/palettes/blue.png")
        val timestamp = Files.getLastModifiedTime(palette.toPath())
        val changed = ImageIO.read(palette)
        changed.setRGB(0, 0, 0xFF123456.toInt())
        ImageIO.write(changed, "png", palette)
        Files.setLastModifiedTime(palette.toPath(), timestamp)
        reload()
        render("plfl")
        assertEquals(0x123456, created.single().colors()[10])

        armor.remove("leggings")
        render("plfl")
        assertEquals(listOf(true, true, false, true), created.single().flags())
        assertEquals(listOf("", "", "", "test:suit", "border"), created.single().strings())
        armor.clear()
        render("plfl")
        assertEquals(bare, created.single())
        armor["chestplate"] = ArmorItem(null, "test:suit", null, null)
        assertEquals(-1F / 16F, render("cape").offset().z)
        armor["helmet"] = ArmorItem(null, "other:suit", null, null)
        render("ph")
        assertTrue(created.single().strings().isEmpty())
        armor["helmet"] = ArmorItem(null, "test:suit", "unknown:pattern", "minecraft:blue")
        render("ph")
        assertEquals(listOf("test:suit"), created.single().strings())
        assertTrue(created.single().floats().any { it > 0F })
        parts = PlayerSkinParts(0)
        render("cape")
        assertTrue(created.isEmpty())
        render("ph")
        assertTrue(created.single().floats().all { it == 0F })
        modules = ModuleConfig(true, true, false)
        obfuscate = true
        val replacement = reload()
        render("pc")
        assertTrue(created.single().strings().isEmpty())
        render("plfl")
        assertEquals(bare.colors().drop(18), created.single().colors())
        assertNotEquals(bare.itemModel(), created.single().itemModel())
        assertTrue("assets/test/items/${created.single().itemModel().path()}.json" in replacement)
        val model = created.single().itemModel()
        val zipper = PackZipper.zipper()
        zipper.assets().obfuscate("reserved")
        val shifted = reload(zipper)
        render("plfl")
        assertNotEquals(model, created.single().itemModel())
        assertTrue("assets/test/items/${created.single().itemModel().path()}.json" in shifted)
        modules = ModuleConfig(true, false, false)
        reload()
        render("ph")
        assertTrue(created.isEmpty())
    }
}
