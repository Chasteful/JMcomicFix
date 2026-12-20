/*
 * This file is part of LiquidBounce (https://github.com/CCBlueX/LiquidBounce)
 *
 * Copyright (c) 2015 - 2026 CCBlueX
 *
 * LiquidBounce is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * LiquidBounce is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with LiquidBounce. If not, see <https://www.gnu.org/licenses/>.
 */
package net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting

import com.mojang.blaze3d.platform.NativeImage
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.list.ItemListValue
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.ccbluex.liquidbounce.render.atlas.AtlasLookup
import net.ccbluex.liquidbounce.render.atlas.EntityImageAtlas
import net.ccbluex.liquidbounce.utils.client.logger
import net.ccbluex.liquidbounce.utils.client.mc
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.texture.AbstractTexture
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.entity.EntityType
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.SpawnEggItem
import net.minecraft.world.level.block.Block
import java.io.IOException

internal object SettingIcons {
    private class EntityTexture(val source: ByteArray, val texture: AbstractTexture?)

    private val entityTextures = HashMap<Identifier, EntityTexture>()

    private fun entityTexture(type: EntityType<*>): AbstractTexture? {
        val id = BuiltInRegistries.ENTITY_TYPE.getKey(type)
        val bytes = (EntityImageAtlas.getEntityImage(id) as? AtlasLookup.Found)?.bytes ?: return null
        entityTextures[id]?.let { cached ->
            if (cached.source === bytes) {
                return cached.texture
            }
        }

        val texture = try {
            val image = NativeImage.read(bytes)
            val created = DynamicTexture(id::toString, image)
            mc.textureManager.register(
                Identifier.fromNamespaceAndPath("liquidbounce", "clickgui/entity/${id.namespace}/${id.path}"),
                created,
            )
            created
        } catch (e: IOException) {
            logger.warn("Failed to read the preview image of entity $id", e)
            null
        }
        entityTextures[id] = EntityTexture(bytes, texture)
        return texture
    }

    fun stackOf(raw: Any?): ItemStack? = when (raw) {
        is ItemListValue.NamedItem<*> -> stackOf(raw.value)
        is ItemStack -> raw.takeUnless { it.isEmpty }
        is Item -> raw.builtInRegistryHolder()
            .takeIf { it.areComponentsBound() }
            ?.let { ItemStack(it) }
            ?.takeUnless { it.isEmpty }
        is EntityType<*> -> SpawnEggItem.byId(raw).map { it.value() }.orElse(null)?.let(::stackOf)
        is Block -> stackOf(raw.asItem())
        else -> null
    }

    fun name(raw: Any?): String {
        if (raw is ItemListValue.NamedItem<*>) {
            return raw.name
        }
        if (raw is EntityType<*>) {
            return raw.description.string
        }
        stackOf(raw)?.let { return it.hoverName.string }
        return raw.toString().substringAfterLast('.').substringAfterLast(':').replace('_', ' ')
    }

    fun draw(graphics: GuiGraphicsExtractor, raw: Any?, x: Float, y: Float, size: Float) {
        if (raw is EntityType<*>) {
            val texture = entityTexture(raw)
            if (texture != null) {
                graphics.blit(
                    texture.textureView, texture.sampler,
                    x.toInt(), y.toInt(), (x + size).toInt(), (y + size).toInt(),
                    0f, 1f, 0f, 1f,
                )
                return
            }
        }
        val stack = stackOf(raw)
        if (stack != null) {
            graphics.item(stack, (x + (size - 16f) / 2f).toInt(), (y + 1f).toInt())
            return
        }
        ClickGuiNativeStyle.rect(graphics, x, y, x + size, y + size, ClickGuiNativeStyle.panelHeader, 3f,
            ClickGuiNativeStyle.border, 0.6f)
        val initial = name(raw).firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        ClickGuiNativeStyle.centeredLabel(graphics, initial, x + size / 2f, y + 2.8f,
            ClickGuiNativeStyle.muted, 0.75f, size - 2f)
    }

    fun collectionOf(value: Value<*>): Collection<Any?> =
        (value.get() as? Collection<*>)?.map { it } ?: emptyList()

    fun copyOf(raw: Collection<*>) = when (raw) {
        is MutableList<*> -> raw.toMutableList()
        is MutableSet<*> -> LinkedHashSet(raw)
        else -> raw.toMutableList()
    }

    @Suppress("UNCHECKED_CAST")
    fun applyCollection(value: Value<*>, collection: MutableCollection<Any?>) {
        (value as Value<Any>).set(collection as Any)
    }
}
