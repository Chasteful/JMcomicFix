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

import com.mojang.blaze3d.platform.InputConstants
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.max

internal class ColorSetting(settings: ClickGuiNativeSettings) : Setting(settings) {
    private val expanded = mutableSetOf<Value<*>>()
    private var editingChannel = -1

    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val color = value.get() as? Color4b ?: return y + 20f
        val isOpen = value in expanded
        drawHeader(graphics, value, color, isOpen, x, y, width)
        val swatch = ClickGuiNativeRect(x + width - 11f, y + 2.5f, x + width, y + 13.5f)
        input.add(ClickGuiNativeHotzone(swatch, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                if (!expanded.add(value)) expanded.remove(value)
            }
        }))
        if (!isOpen) return y + 21f
        drawChannels(graphics, value, color, x, y, width)
        return y + 42f
    }

    private fun drawHeader(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        color: Color4b,
        isOpen: Boolean,
        x: Float,
        y: Float,
        width: Float,
    ) {
        val hex = if (color.a == 255) {
            "#%02X%02X%02X".format(color.r, color.g, color.b)
        } else {
            "#%02X%02X%02X%02X".format(color.a, color.r, color.g, color.b)
        }
        ClickGuiNativeStyle.label(graphics, value.name, x, y + 3.8f, ClickGuiNativeStyle.text, 0.95f,
            max(0f, width - 52f))
        ClickGuiNativeStyle.rightLabel(graphics, hex, x + width - 14f, y + 4.8f,
            ClickGuiNativeStyle.muted, 0.78f, width * 0.5f)
        val swatch = ClickGuiNativeRect(x + width - 11f, y + 2.5f, x + width, y + 13.5f)
        ClickGuiNativeStyle.rect(graphics, swatch.left, swatch.top, swatch.right, swatch.bottom, color, 2f,
            if (isOpen) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.border)
    }

    private fun drawChannels(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        color: Color4b,
        x: Float,
        y: Float,
        width: Float,
    ) {
        val gap = 3f
        val boxWidth = (width - gap * 3f) / 4f
        val channels = listOf(color.r, color.g, color.b, color.a)
        val names = listOf("R", "G", "B", "A")
        for (index in 0..3) {
            val left = x + index * (boxWidth + gap)
            val bounds = ClickGuiNativeRect(left, y + 18f, left + boxWidth, y + 36f)
            val active = screen.editingValue === value && editingChannel == index
            ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom,
                ClickGuiNativeStyle.panelAlt, 3f,
                if (active) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.border)
            ClickGuiNativeStyle.label(graphics, "${names[index]} ${channels[index]}", left + 3f, y + 23.5f,
                if (active) ClickGuiNativeStyle.text else ClickGuiNativeStyle.muted, 0.8f, boxWidth - 6f)
            input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    editingChannel = index
                    beginTextEditor(value, channels[index].toString(), onlyDigits = true,
                        onValue = { text -> applyColorChannel(value, index, text) })
                }
            }))
        }
    }
}
