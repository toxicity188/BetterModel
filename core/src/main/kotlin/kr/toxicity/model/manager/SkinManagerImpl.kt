/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.manager

import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.RemovalCause
import io.github.toxicity188.playermodel.PlayerModel
import io.github.toxicity188.playermodel.model.ModelData
import kr.toxicity.model.api.armor.ArmorItem
import kr.toxicity.model.api.armor.ArmorItemProvider
import kr.toxicity.model.api.armor.EquipmentSlot
import kr.toxicity.model.api.data.renderer.RenderSource
import kr.toxicity.model.api.entity.BasePlayer
import kr.toxicity.model.api.event.CreatePlayerSkinEvent
import kr.toxicity.model.api.event.RemovePlayerSkinEvent
import kr.toxicity.model.api.manager.SkinManager
import kr.toxicity.model.api.nms.Profiled
import kr.toxicity.model.api.pack.PackZipper
import kr.toxicity.model.api.platform.PlatformPlayer
import kr.toxicity.model.api.player.PlayerLimb
import kr.toxicity.model.api.player.PlayerSkinParts
import kr.toxicity.model.api.profile.ModelProfile
import kr.toxicity.model.api.profile.ModelProfileInfo
import kr.toxicity.model.api.skin.SkinData
import kr.toxicity.model.api.util.MathUtil
import kr.toxicity.model.api.util.TransformedItemStack
import kr.toxicity.model.manager.playermodel.EncodedSkin
import kr.toxicity.model.manager.playermodel.Equipment
import kr.toxicity.model.manager.playermodel.PlayerModelAdapter
import kr.toxicity.model.manager.playermodel.validateKeys
import kr.toxicity.model.util.*
import org.joml.Vector3f
import java.awt.image.BufferedImage
import java.net.URI
import java.net.http.HttpResponse
import java.util.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

object SkinManagerImpl : SkinManager, GlobalManager {

    private val profileCache = Caffeine.newBuilder()
        .expireAfterAccess(5, TimeUnit.MINUTES)
        .removalListener<UUID, SkinDataImpl> { key, value, cause ->
            if (cause == RemovalCause.EXPIRED && key != null && value != null) {
                handleExpiration(key, value)
            }
        }
        .build<UUID, SkinDataImpl>()

    private val fallback by lazy {
        PLATFORM.getResource("fallback_skin.png")!!.use {
            SkinDataImpl(ModelProfile.UNKNOWN, ImageIO.read(it), null)
        }
    }

    private fun handleExpiration(key: UUID, skin: SkinDataImpl) {
        skin.profile().let {
            if (!callEvent { RemovePlayerSkinEvent(it) } || it.playerEquals()) profileCache.put(key, skin)
        }
    }

    private fun ModelProfile.playerEquals() = player()?.let { player ->
        ModelProfile.of(player).info()
    } == info()

    override fun fallback(): SkinData = fallback

    override fun complete(profile: ModelProfile.Uncompleted): CompletableFuture<out SkinData> {
        if (profile.info() == ModelProfileInfo.UNKNOWN) return CompletableFuture.completedFuture(fallback)
        return profileCache.getIfPresent(profile.info().id)?.let { CompletableFuture.completedFuture(it) } ?: profile.complete().thenApply { provided ->
            CreatePlayerSkinEvent(provided).run {
                call()
                modelProfile
            }
        }.thenComposeAsync compose@ { selected ->
            val skin = selected.skin().skin ?: return@compose CompletableFuture.completedFuture(fallback)
            val cape = selected.skin().cape
            httpClient {
                fun URI.toFuture() = sendAsync(
                    buildHttpRequest {
                        uri(this@toFuture)
                        GET()
                    },
                    HttpResponse.BodyHandlers.ofInputStream()
                ).thenComposeAsync { request ->
                    CompletableFuture.supplyAsync { request.body().use { ImageIO.read(it) } }
                }
                skin.toFuture().thenCombine(cape?.toFuture() ?: CompletableFuture.completedFuture(null)) { skin, cape ->
                    SkinDataImpl(
                        selected,
                        skin?.takeIf { it.validSize() } ?: return@thenCombine fallback,
                        cape?.takeIf { it.validSize() }
                    ).apply {
                        profileCache.put(profile.info().id, this)
                    }
                }
            }.getOrElse {
                it.handleException("Unable to read this skin: ${selected.info().name}")
                CompletableFuture.completedFuture(fallback)
            }
        }.exceptionally {
            it.handleException("unable to read this skin: ${profile.info().name}")
            profileCache.invalidate(profile.info().id)
            fallback
        }
    }

    override fun removeCache(profile: ModelProfile) {
        profileCache.invalidate(profile.info().id)
        invalidateArmor(profile.info().id)
    }

    private val providers = CopyOnWriteArrayList<Registration>()
    private val equipmentCache = Caffeine.newBuilder()
        .expireAfterWrite(MathUtil.MINECRAFT_TICK_MILLS.toLong(), TimeUnit.MILLISECONDS)
        .build<UUID, Equipment>()

    private class Registration(val provider: ArmorItemProvider) : ArmorItemProvider.Registration {
        override fun unregister() {
            if (providers.remove(this)) equipmentCache.invalidateAll()
        }
    }

    override fun addArmorProvider(provider: ArmorItemProvider): ArmorItemProvider.Registration {
        if (!provider.checkEnabled()) return ArmorItemProvider.Registration {}
        val registration = Registration(provider)
        providers.add(registration)
        equipmentCache.invalidateAll()
        return registration
    }

    override fun invalidateArmor(player: UUID) = equipmentCache.invalidate(player)

    private fun ArmorItemProvider.checkEnabled() = try {
        isEnabled
    } catch (failure: Exception) {
        failure.handleException("Unable to check armor provider ${javaClass.name}")
        false
    }

    private fun Profiled.overrides(): Equipment? {
        if (providers.isEmpty()) return null
        val player = when (this) {
            is RenderSource.Player -> entity().platform()
            is BasePlayer -> platform()
            else -> return null
        }
        val id = player.uuid()
        equipmentCache.getIfPresent(id)?.let { return it }
        if (providers.removeIf { !it.provider.checkEnabled() }) equipmentCache.invalidateAll()
        return equipmentCache.get(id) {
            Equipment(
                player.resolve(EquipmentSlot.HEAD),
                player.resolve(EquipmentSlot.CHEST),
                player.resolve(EquipmentSlot.LEGS),
                player.resolve(EquipmentSlot.FEET)
            )
        }
    }

    private fun PlatformPlayer.resolve(slot: EquipmentSlot): ArmorItem? {
        for (registration in providers) {
            try {
                val item = registration.provider.provide(this, slot) ?: continue
                if (item == ArmorItem.EMPTY) return item
                item.validateKeys()
                return item
            } catch (failure: Exception) {
                failure.handleException("Armor provider ${registration.provider.javaClass.name} failed for ${uuid()} in $slot")
            }
        }
        return null
    }

    private inline fun ArmorItem?.orFallback(fallback: () -> ArmorItem?) = if (this == ArmorItem.EMPTY) null else this ?: fallback()

    private fun BufferedImage.validSize() = width == 64 && (height == 64 || height == 32)

    @Volatile
    private var adapter: PlayerModelAdapter? = null

    override fun reload(pipeline: ReloadPipeline, zipper: PackZipper) {
        adapter = if (CONFIG.module().playerAnimation) PlayerModelAdapter.load(zipper, adapter) else null
        equipmentCache.invalidateAll()
    }

    override fun end() {
        profileCache.cleanUp()
        providers.clear()
        equipmentCache.invalidateAll()
        adapter = null
    }

    internal class SkinDataImpl(
        private val profile: ModelProfile,
        private val skin: BufferedImage,
        private val cape: BufferedImage?
    ) : SkinData {
        private var encoded: EncodedSkin? = null

        override fun profile(): ModelProfile = profile

        override fun item(limb: PlayerLimb, player: Profiled?): TransformedItemStack {
            if (limb == PlayerLimb.CAPE && player == null) return TransformedItemStack.empty()
            val snapshot = adapter?.model ?: return TransformedItemStack.empty()
            val parts = player?.skinParts() ?: PlayerSkinParts.DEFAULT
            val armor = player?.armors()
            val enabled = snapshot.equipmentSlots().isNotEmpty()
            val overrides = if (enabled) player?.overrides() else null
            val equipment = if (enabled && armor != null && limb != PlayerLimb.CAPE) {
                Equipment(
                    overrides?.helmet.orFallback(armor::helmet),
                    overrides?.chestplate.orFallback(armor::chestplate),
                    overrides?.leggings.orFallback(armor::leggings),
                    overrides?.boots.orFallback(armor::boots)
                )
            } else null
            val data = part(snapshot, limb, parts, equipment) ?: return TransformedItemStack.empty()
            val item = PLATFORM.nms().createSkinItem(
                data.itemModel().toString(),
                data.floats(),
                data.flags(),
                data.strings(),
                data.colors()
            )
            return if (limb == PlayerLimb.CAPE && overrides?.chestplate.orFallback { armor?.chestplate() } != null) {
                item.offset(Vector3f(0F, 0F, -1F / 16F))
            } else item
        }

        @Synchronized
        private fun part(
            snapshot: PlayerModel,
            limb: PlayerLimb,
            parts: PlayerSkinParts,
            armor: Equipment?
        ): ModelData? {
            val current = encoded?.takeIf { it.model === snapshot && it.parts == parts }
                ?: EncodedSkin(snapshot, parts, skin, cape, profile.skin().slim).also { encoded = it }
            return current.part(limb, armor)
        }
    }
}
