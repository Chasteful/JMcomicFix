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
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.max

internal open class BindSetting(settings: ClickGuiNativeSettings) : Setting(settings) {
    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val capturing = settings.bindingCapture.isCapturingFor(value)
        val bounds = ClickGuiNativeRect(x, y, x + width, y + 30f)
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom,
            ClickGuiNativeStyle.panelAlt, 3f,
            if (capturing) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.border,
            if (capturing) 1.3f else 1f)
        ClickGuiNativeStyle.label(graphics, value.name, x + 6f, y + 5f, ClickGuiNativeStyle.text, 0.9f,
            max(0f, width - 12f))
        val binding = if (capturing) "Press input..." else bindingLabel(value)
        ClickGuiNativeStyle.label(graphics, binding, x + 6f, y + 16f,
            if (capturing) ClickGuiNativeStyle.text else ClickGuiNativeStyle.muted, 0.82f, max(0f, width - 12f))
        input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                settings.bindingCapture.begin(value)
            } else if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                settings.bindingCapture.unbind(value)
            }
        }))
        return y + 34f
    }
}
