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
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.max

internal class ToggleableSetting(settings: ClickGuiNativeSettings) :
    GroupSetting(settings) {
    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val toggle = value as? ToggleableValueGroup ?: return y
        val isExpanded = settings.isExpanded(toggle)
        val bounds = ClickGuiNativeRect(x, y, x + width, y + 20f)
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom,
            ClickGuiNativeStyle.panelAlt, 3f)
        ClickGuiNativeStyle.label(graphics, toggle.name, x + 6f, y + 4.6f,
            if (toggle.enabled) ClickGuiNativeStyle.text else ClickGuiNativeStyle.muted, 0.95f,
            max(0f, width - 36f))
        drawArrow(graphics, x + width - 22f, y + 4.7f, isExpanded)
        ClickGuiNativeStyle.toggle(graphics, x + width - 11f, y + 4.6f, toggle.enabled)
        input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                settings.toggleExpanded(toggle)
            }
        }))
        val switch = ClickGuiNativeRect(x + width - 22f, y, x + width, y + 20f)
        input.add(ClickGuiNativeHotzone(switch, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                toggle.enabled = !toggle.enabled
            }
        }))
        if (!isExpanded) return y + 24f
        val childTop = y + 23f
        val bottom = drawChildren(graphics, toggle, x + 4f, childTop, width - 4f, toggle.enabledValue)
        if (bottom > childTop) {
            ClickGuiNativeStyle.rect(graphics, x + 1f, childTop - 2f, x + 2f, bottom - 2f,
                ClickGuiNativeStyle.accentTrack, 0.5f)
        }
        return bottom + 4f
    }
}
