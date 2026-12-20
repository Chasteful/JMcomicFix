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
import net.ccbluex.liquidbounce.config.types.list.ChoiceListValue
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.minecraft.client.gui.GuiGraphicsExtractor

internal class ChoiceSetting(settings: ClickGuiNativeSettings) : Setting(settings) {
    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val choiceValue = value as? ChoiceListValue<*> ?: return y + 22f
        val current = choiceValue.get()?.tag ?: rawText(choiceValue)
        val isOpen = settings.isExpanded(value)
        val bounds = ClickGuiNativeRect(x, y, x + width, y + 19f)
        button(graphics, bounds, "${choiceValue.name} • $current", accentFill = true)
        drawArrow(graphics, bounds.right - 6f, y + 4.6f, isOpen, ClickGuiNativeStyle.text)
        input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                settings.toggleExpanded(value)
            }
        }))
        if (!isOpen) return y + 22f
        var cursor = y + 21f
        for (option in choiceValue.choices) {
            val row = ClickGuiNativeRect(x, cursor, x + width, cursor + 17f)
            val active = option.tag == current
            ClickGuiNativeStyle.rect(graphics, row.left, row.top, row.right, row.bottom,
                if (active) ClickGuiNativeStyle.accentSoft else ClickGuiNativeStyle.panelAlt, 2f)
            ClickGuiNativeStyle.label(graphics, option.tag, x + 7f, cursor + 4f,
                if (active) ClickGuiNativeStyle.text else ClickGuiNativeStyle.dimmed, 0.85f, width - 14f)
            input.add(ClickGuiNativeHotzone(row, onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    runCatching { choiceValue.setByString(option.tag) }
                    settings.setExpanded(value, false)
                }
            }))
            cursor += 18f
        }
        return cursor + 3f
    }
}
