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
import kotlin.math.min

internal class MutableListSetting(settings: ClickGuiNativeSettings) :
    Setting(settings) {
    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val entries = SettingIcons.collectionOf(value)
        var cursor = header(graphics, value, x, y, width, entries.size.toString())
        for ((index, raw) in entries.withIndex()) {
            val row = ClickGuiNativeRect(x, cursor, x + width - 18f, cursor + 18f)
            ClickGuiNativeStyle.rect(graphics, row.left, row.top, row.right, row.bottom,
                ClickGuiNativeStyle.panelAlt, 3f)
            ClickGuiNativeStyle.label(graphics, raw?.toString().orEmpty(), x + 5f, cursor + 4.4f,
                ClickGuiNativeStyle.text, 0.82f, max(0f, width - 28f))
            val remove = ClickGuiNativeRect(x + width - 16f, cursor, x + width, cursor + 18f)
            ClickGuiNativeStyle.rect(graphics, remove.left, remove.top, remove.right, remove.bottom,
                ClickGuiNativeStyle.panelAlt, 3f, ClickGuiNativeStyle.border)
            ClickGuiNativeStyle.centeredLabel(graphics, "x", x + width - 8f, cursor + 4.4f,
                ClickGuiNativeStyle.danger, 0.82f, 10f)
            input.add(ClickGuiNativeHotzone(row, onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    editEntry(value, index, raw?.toString().orEmpty())
                }
            }))
            input.add(ClickGuiNativeHotzone(remove, onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    removeEntry(value, index)
                }
            }))
            cursor += 20f
        }
        val add = ClickGuiNativeRect(x, cursor + 1f, x + min(width, 96f), cursor + 19f)
        button(graphics, add, "+ Add value", activeOutline = true)
        input.add(ClickGuiNativeHotzone(add, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                beginTextEditor(value, "") { text -> appendEntry(value, text) }
            }
        }))
        return cursor + 24f
    }

    private fun editEntry(value: Value<*>, index: Int, current: String) {
        beginTextEditor(value, current) { text ->
            val copy = SettingIcons.copyOf(
                SettingIcons.collectionOf(value)
            ) as? MutableList<Any?> ?: return@beginTextEditor
            if (index !in copy.indices) return@beginTextEditor
            copy[index] = text
            SettingIcons.applyCollection(value, copy)
        }
    }

    private fun appendEntry(value: Value<*>, text: String) {
        if (text.isEmpty()) return
        val copy = SettingIcons.copyOf(SettingIcons.collectionOf(value))
        copy.add(text)
        SettingIcons.applyCollection(value, copy)
    }

    private fun removeEntry(value: Value<*>, index: Int) {
        val copy = SettingIcons.copyOf(
            SettingIcons.collectionOf(value)
        ) as? MutableList<Any?> ?: return
        if (index in copy.indices) {
            copy.removeAt(index)
            SettingIcons.applyCollection(value, copy)
        }
    }
}
