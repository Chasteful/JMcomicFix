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
import net.ccbluex.liquidbounce.config.types.group.Mode
import net.ccbluex.liquidbounce.config.types.group.ModeValueGroup
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.max

internal class ModeSetting(settings: ClickGuiNativeSettings) :
    GroupSetting(settings) {
    private val openModes = mutableSetOf<ModeValueGroup<*>>()

    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val group = value as? ModeValueGroup<*> ?: return y
        val isOpen = group in openModes
        val isExpanded = settings.isExpanded(group)
        val bounds = ClickGuiNativeRect(x, y, x + width - 16f, y + 20f)
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom,
            ClickGuiNativeStyle.accent, 3f)
        ClickGuiNativeStyle.label(graphics, "${group.name} • ${group.activeMode.name}", x + 6f, y + 5f,
            ClickGuiNativeStyle.text, 0.86f, max(0f, width - 42f))
        drawArrow(graphics, bounds.right - 4f, y + 4.7f, isOpen, ClickGuiNativeStyle.text)
        val arrowBounds = ClickGuiNativeRect(x + width - 16f, y, x + width, y + 20f)
        drawArrow(graphics, x + width - 3f, y + 4.7f, isExpanded)
        input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                if (!openModes.add(group)) openModes.remove(group)
            }
        }))
        input.add(ClickGuiNativeHotzone(arrowBounds, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                settings.toggleExpanded(group)
            }
        }))
        var cursor = y + 22f
        if (isOpen) cursor = drawModeOptions(graphics, group, x, cursor, width)
        if (!isExpanded) return cursor + 2f
        val childTop = cursor + 1f
        var childCursor = childTop
        for (entry in group.activeMode.inner) {
            if (!entry.visibleCondition.asBoolean) continue
            childCursor = settings.drawEntry(graphics, entry, x + 4f, childCursor, width - 4f)
        }
        if (childCursor > childTop) {
            ClickGuiNativeStyle.rect(graphics, x + 1f, childTop, x + 2f, childCursor - 2f,
                ClickGuiNativeStyle.accentTrack, 0.5f)
        }
        return childCursor + 4f
    }

    private fun drawModeOptions(
        graphics: GuiGraphicsExtractor,
        group: ModeValueGroup<*>,
        x: Float,
        startY: Float,
        width: Float,
    ): Float {
        var cursor = startY
        for (mode in group.modes) {
            drawModeOption(graphics, group, mode, x, cursor, width)
            cursor += 19f
        }
        return cursor + 2f
    }

    private fun drawModeOption(
        graphics: GuiGraphicsExtractor,
        group: ModeValueGroup<*>,
        mode: Mode,
        x: Float,
        y: Float,
        width: Float,
    ) {
        val row = ClickGuiNativeRect(x, y, x + width, y + 18f)
        val active = mode === group.activeMode
        ClickGuiNativeStyle.rect(graphics, row.left, row.top, row.right, row.bottom,
            if (active) ClickGuiNativeStyle.accentSoft else ClickGuiNativeStyle.panelAlt, 2f,
            if (active) ClickGuiNativeStyle.accentTrack else ClickGuiNativeStyle.border)
        ClickGuiNativeStyle.label(graphics, mode.name, x + 7f, y + 4.4f,
            if (active) ClickGuiNativeStyle.text else ClickGuiNativeStyle.dimmed, 0.85f, width - 14f)
        input.add(ClickGuiNativeHotzone(row, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                if (!active) runCatching { group.setByString(mode.name) }
                openModes.remove(group)
            }
        }))
    }
}
