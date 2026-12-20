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

internal class RegistryListSetting(settings: ClickGuiNativeSettings) :
    Setting(settings) {
    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val entries = SettingIcons.collectionOf(value)
        val isExpanded = settings.isExpanded(value)
        header(graphics, value, x, y, width, entries.size.toString(), arrowExpanded = isExpanded)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(x, y, x + width, y + 18f), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) settings.toggleExpanded(value)
        }))
        if (!isExpanded) return y + 20f
        var cursor = y + 21f
        if (entries.isEmpty()) {
            ClickGuiNativeStyle.label(graphics, "No items selected", x + 5f, cursor + 3f,
                ClickGuiNativeStyle.muted, 0.82f, max(0f, width - 10f))
            return cursor + 18f
        }
        for (entry in entries) {
            val row = ClickGuiNativeRect(x, cursor, x + width, cursor + 20f)
            ClickGuiNativeStyle.rect(graphics, row.left, row.top, row.right, row.bottom,
                ClickGuiNativeStyle.panelAlt, 3f)
            SettingIcons.draw(graphics, entry, x + 4f, cursor + 2f, 16f)
            ClickGuiNativeStyle.label(graphics, SettingIcons.name(entry), x + 24f,
                cursor + 5f, ClickGuiNativeStyle.text, 0.84f, max(0f, width - 46f))
            ClickGuiNativeStyle.centeredLabel(graphics, "x", x + width - 10f, cursor + 5f,
                ClickGuiNativeStyle.danger, 0.84f, 14f)
            input.add(ClickGuiNativeHotzone(row, onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) remove(value, entry)
            }))
            cursor += 22f
        }
        return cursor + 4f
    }

    private fun remove(value: Value<*>, entry: Any?) {
        val copy = SettingIcons.copyOf(SettingIcons.collectionOf(value))
        if (copy.remove(entry)) {
            SettingIcons.applyCollection(value, copy)
        }
    }
}
