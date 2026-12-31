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
package net.ccbluex.liquidbounce.features.module.modules.render.clickgui

import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.ccbluex.liquidbounce.render.FontManager
import net.ccbluex.liquidbounce.render.drawRoundedRect
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import kotlin.math.max

internal object ClickGuiNativeStyle {
    private val fontScale: Float
        get() = ModuleClickGui.fontSize / 18f

    val accent = Color4b(70, 119, 255, 255)
    val accentSoft = Color4b(70, 119, 255, 31)
    val accentTrack = Color4b(28, 48, 102, 255)
    val overlay = Color4b(0, 0, 0, 153)
    val panel = Color4b(20, 20, 20, 204)
    val panelHeader = Color4b(20, 20, 20, 230)
    val panelBody = Color4b(20, 20, 20, 204)
    val panelAlt = Color4b(20, 20, 20, 110)
    val border = Color4b(205, 214, 244, 36)
    val track = Color4b(41, 43, 49, 235)
    val text = Color4b(205, 214, 244, 255)
    val dimmed = Color4b(211, 211, 211, 255)
    val muted = Color4b(205, 214, 244, 155)
    val hint = Color4b(205, 214, 244, 102)
    val danger = Color4b(252, 65, 48, 255)
    val shadow = Color4b(0, 0, 0, 110)
    val switchTrack = Color4b(92, 96, 110, 255)
    val grid = Color4b(128, 128, 128, 64)

    fun rect(
        graphics: GuiGraphicsExtractor,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        fill: Color4b,
        radius: Float = 4f,
        outline: Color4b = Color4b.TRANSPARENT,
        outlineWidth: Float = 1f,
    ) {
        graphics.drawRoundedRect(
            left,
            top,
            right,
            bottom,
            radius,
            fillColor = fill,
            outlineColor = outline,
            outlineWidth = outlineWidth,
        )
    }

    fun label(
        graphics: GuiGraphicsExtractor,
        value: String,
        x: Float,
        y: Float,
        color: Color4b = text,
        scale: Float = 1f,
        maxWidth: Float = Float.POSITIVE_INFINITY,
    ): Float {
        if (!FontManager.isLoaded) {
            return 0f
        }

        val font = FontManager.FONT_RENDERER
        val fitted = fit(value, scale, maxWidth)
        return font.draw(graphics, Component.literal(fitted), x, y, color,
            scale = font.scaleToVanillaFont * scale * fontScale)
    }

    fun width(value: String, scale: Float = 1f): Float {
        if (!FontManager.isLoaded) {
            return 0f
        }

        val font = FontManager.FONT_RENDERER
        return font.getStringWidth(Component.literal(value), font.scaleToVanillaFont * scale * fontScale)
    }

    fun height(scale: Float = 1f): Float {
        if (!FontManager.isLoaded) {
            return 0f
        }

        val font = FontManager.FONT_RENDERER
        return font.height * font.scaleToVanillaFont * scale * fontScale
    }

    fun centeredLabel(
        graphics: GuiGraphicsExtractor,
        value: String,
        centerX: Float,
        y: Float,
        color: Color4b = text,
        scale: Float = 1f,
        maxWidth: Float = Float.POSITIVE_INFINITY,
    ): Float {
        if (!FontManager.isLoaded) {
            return 0f
        }

        val font = FontManager.FONT_RENDERER
        val fitted = fit(value, scale, maxWidth)
        val actualScale = font.scaleToVanillaFont * scale * fontScale
        val fittedWidth = font.getStringWidth(Component.literal(fitted), actualScale)
        return font.draw(graphics, Component.literal(fitted), centerX - fittedWidth / 2f, y, color,
            scale = actualScale)
    }

    fun rightLabel(
        graphics: GuiGraphicsExtractor,
        value: String,
        right: Float,
        y: Float,
        color: Color4b = text,
        scale: Float = 1f,
        maxWidth: Float = Float.POSITIVE_INFINITY,
    ): Float {
        if (!FontManager.isLoaded) {
            return 0f
        }

        val font = FontManager.FONT_RENDERER
        val fitted = fit(value, scale, maxWidth)
        val actualScale = font.scaleToVanillaFont * scale * fontScale
        val fittedWidth = font.getStringWidth(Component.literal(fitted), actualScale)
        return font.draw(graphics, Component.literal(fitted), right - fittedWidth, y, color, scale = actualScale)
    }

    fun toggle(graphics: GuiGraphicsExtractor, left: Float, top: Float, enabled: Boolean) {
        rect(graphics, left, top + 1f, left + 10f, top + 5f, if (enabled) accentTrack else switchTrack, 2f)
        val knobLeft = if (enabled) left + 5f else left
        rect(graphics, knobLeft, top, knobLeft + 5f, top + 5f, if (enabled) accent else text, 2.5f)
    }

    fun scrollbar(
        graphics: GuiGraphicsExtractor,
        left: Float,
        right: Float,
        viewport: ClickGuiNativeRect,
        scroll: Float,
        contentHeight: Float,
    ) {
        val maxScroll = contentHeight - viewport.height
        if (maxScroll <= 0f) {
            return
        }
        rect(graphics, left, viewport.top, right, viewport.bottom, border, 0.5f)
        val thumbHeight = max(16f, viewport.height * viewport.height / contentHeight)
        val thumbTop = viewport.top + scroll / maxScroll * (viewport.height - thumbHeight)
        rect(graphics, left, thumbTop, right, thumbTop + thumbHeight, muted, 0.5f)
    }

    private fun fit(value: String, scale: Float, maxWidth: Float): String {
        if (width(value, scale) <= maxWidth) {
            return value
        }

        var end = value.length
        while (end > 0) {
            val candidate = value.substring(0, end) + "…"
            if (width(candidate, scale) <= maxWidth) {
                return candidate
            }
            end--
        }
        return "…"
    }
}
