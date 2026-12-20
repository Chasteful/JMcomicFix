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
import net.ccbluex.liquidbounce.config.types.list.ItemListValue
import net.ccbluex.liquidbounce.config.types.list.ItemListValue.NamedItem
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeTextEditor
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.max

internal class NamedItemListSetting(settings: ClickGuiNativeSettings) :
    Setting(settings) {
    private val searches = mutableMapOf<Value<*>, String>()

    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val list = value as? ItemListValue<*, *> ?: return header(graphics, value, x, y, width) + 4f
        val selected = SettingIcons.collectionOf(value)
        val options = list.items.map { it }
        val isExpanded = settings.isExpanded(value)
        val query = searches[value].orEmpty()
        header(graphics, value, x, y, width, "${selected.size}/${options.size}", arrowExpanded = isExpanded)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(x, y, x + width, y + 18f), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && !settings.toggleExpanded(value)) {
                searches.remove(value)
            }
        }))
        if (!isExpanded) return y + 20f
        var cursor = y + 21f
        drawSearchField(graphics, value, query, x, cursor, width) { beginSearch(value, query) }
        cursor += 22f
        val matching = options.filter { matchesSearch(it.name, query) }
        if (matching.isEmpty()) {
            ClickGuiNativeStyle.label(graphics, "No matching items", x + 5f, cursor + 3f,
                ClickGuiNativeStyle.muted, 0.82f, max(0f, width - 10f))
            return cursor + 18f
        }
        for (item in matching) {
            drawItemRow(graphics, value, item, selected, x, cursor, width)
            cursor += 22f
        }
        return cursor + 4f
    }

    private fun beginSearch(value: Value<*>, query: String) {
        screen.beginValueEditor(value, ClickGuiNativeTextEditor(
            original = query,
            onSubmit = { searches[value] = it },
            onChange = { searches[value] = it },
        ))
    }

    private fun drawItemRow(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        item: NamedItem<*>,
        selected: Collection<*>,
        x: Float,
        y: Float,
        width: Float,
    ) {
        val row = ClickGuiNativeRect(x, y, x + width, y + 20f)
        ClickGuiNativeStyle.rect(graphics, row.left, row.top, row.right, row.bottom,
            ClickGuiNativeStyle.panelAlt, 3f)
        SettingIcons.draw(graphics, item.value, x + 4f, y + 2f, 16f)
        ClickGuiNativeStyle.label(graphics, item.name, x + 24f, y + 5f,
            ClickGuiNativeStyle.text, 0.84f, max(0f, width - 46f))
        val active = selected.contains(item.value)
        ClickGuiNativeStyle.centeredLabel(graphics, if (active) "v" else "-", x + width - 10f,
            y + 5f, if (active) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.muted, 0.84f, 14f)
        input.add(ClickGuiNativeHotzone(row, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                val copy = LinkedHashSet(selected)
                if (active) copy.remove(item.value) else copy.add(item.value)
                SettingIcons.applyCollection(value, copy)
            }
        }))
    }
}
