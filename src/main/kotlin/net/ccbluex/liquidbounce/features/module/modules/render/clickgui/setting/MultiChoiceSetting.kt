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
import net.ccbluex.liquidbounce.config.types.list.MultiChoiceListValue
import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.minecraft.client.gui.GuiGraphicsExtractor

internal class MultiChoiceSetting(settings: ClickGuiNativeSettings) : Setting(settings) {
    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        @Suppress("UNCHECKED_CAST")
        val multi = value as? MultiChoiceListValue<Tagged>
            ?: return SummarySetting(settings).draw(graphics, value, x, y, width)
        val isOpen = settings.isExpanded(value)
        val selected = multi.get()
        val summary = "${selected.size}/${multi.choices.size}"
        val bottom = header(graphics, value, x, y, width, summary, arrowExpanded = isOpen)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(x, y, x + width, bottom), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                settings.toggleExpanded(value)
            }
        }))
        if (!isOpen) return y + 21f
        var cursorX = x
        var lineTop = y + 19f
        for (choice in multi.choices) {
            val chipWidth = (ClickGuiNativeStyle.width(choice.tag, 0.85f) + 16f).coerceAtMost(width)
            if (cursorX > x && cursorX + chipWidth > x + width) {
                cursorX = x
                lineTop += 21f
            }
            val bounds = ClickGuiNativeRect(cursorX, lineTop, cursorX + chipWidth, lineTop + 18f)
            val active = choice in selected
            drawChoice(graphics, choice, bounds, active)
            input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    multi.toggle(choice)
                }
            }))
            cursorX += chipWidth + 4f
        }
        return lineTop + 23f
    }

    private fun drawChoice(
        graphics: GuiGraphicsExtractor,
        choice: Tagged,
        bounds: ClickGuiNativeRect,
        active: Boolean,
    ) {
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom,
            if (active) ClickGuiNativeStyle.accentSoft else ClickGuiNativeStyle.panelAlt, 3f,
            if (active) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.border)
        ClickGuiNativeStyle.label(graphics, choice.tag, bounds.left + 7f, bounds.top + 4.4f,
            if (active) ClickGuiNativeStyle.text else ClickGuiNativeStyle.dimmed, 0.85f, bounds.width - 10f)
    }
}
