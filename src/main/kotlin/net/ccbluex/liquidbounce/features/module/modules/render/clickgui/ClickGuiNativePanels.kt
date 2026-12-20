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

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.features.module.ModuleCategory
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.ccbluex.liquidbounce.integration.interop.persistant.PersistentLocalStorage

internal class ClickGuiNativePanel(
    val category: ModuleCategory,
    var left: Float,
    var top: Float,
    var expanded: Boolean,
    var scrollTop: Float,
    var zIndex: Int,
) {
    var viewport = ClickGuiNativeRect(0f, 0f, 0f, 0f)
    var contentHeight = 0f
}

internal class ClickGuiNativePanels(private val scale: Float) {
    private val panels = LinkedHashMap<ModuleCategory, ClickGuiNativePanel>()
    private var maxZIndex = 0
    private var selectedModules: Set<String> = readSelection()

    val restoredSelections: Set<String>
        get() = selectedModules

    init {
        for (raw in PersistentLocalStorage.map.filterKeys { it.startsWith(PREFIX) }.values) {
            maxZIndex = maxOf(maxZIndex, read(raw)?.zIndex ?: 0)
        }
        for ((index, category) in ModuleCategories.entries.withIndex()) {
            val saved = read(PersistentLocalStorage.map[PREFIX + category.tag])
            panels[category] = ClickGuiNativePanel(
                category = category,
                left = (saved?.left ?: 20f) * scale,
                top = (saved?.top ?: (index * 50f + 20f)) * scale,
                expanded = saved?.expanded ?: false,
                scrollTop = (saved?.scrollTop ?: 0f) * scale,
                zIndex = saved?.zIndex ?: 0,
            )
        }
    }

    val ordered: Collection<ClickGuiNativePanel>
        get() = panels.values.sortedBy { it.zIndex }

    operator fun get(category: ModuleCategory): ClickGuiNativePanel = panels.getValue(category)

    fun raise(panel: ClickGuiNativePanel) {
        panel.zIndex = ++maxZIndex
    }

    fun store(panel: ClickGuiNativePanel) {
        val json = JsonObject().apply {
            addProperty("top", panel.top / scale)
            addProperty("left", panel.left / scale)
            addProperty("expanded", panel.expanded)
            addProperty("scrollTop", panel.scrollTop / scale)
            addProperty("zIndex", panel.zIndex)
        }
        PersistentLocalStorage.map[PREFIX + panel.category.tag] = json.toString()
    }

    fun storeSelection(modules: Collection<String>) {
        selectedModules = modules.toSet()
        if (modules.isEmpty()) {
            PersistentLocalStorage.map.remove(SELECTION_KEY)
        } else {
            PersistentLocalStorage.map[SELECTION_KEY] = JsonObject().apply {
                add("modules", JsonArray().apply {
                    modules.forEach { add(it) }
                })
            }.toString()
        }
    }

    fun flush() {
        PersistentLocalStorage.saveToDisk()
        ModuleClickGui.sync()
    }

    private data class StoredPanel(
        val left: Float,
        val top: Float,
        val expanded: Boolean,
        val scrollTop: Float,
        val zIndex: Int,
    )

    private fun read(raw: String?): StoredPanel? {
        val json = raw?.let { value ->
            runCatching { JsonParser.parseString(value).asJsonObject }.getOrNull()
        } ?: return null
        return StoredPanel(
            left = json.number("left") ?: 20f,
            top = json.number("top") ?: 20f,
            expanded = json.get("expanded")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false,
            scrollTop = json.number("scrollTop") ?: 0f,
            zIndex = json.number("zIndex")?.toInt() ?: 0,
        )
    }

    private fun JsonObject.number(name: String): Float? =
        get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asFloat

    private fun readSelection(): Set<String> {
        val raw = PersistentLocalStorage.map[SELECTION_KEY] ?: return emptySet()
        return runCatching {
            val json = JsonParser.parseString(raw).asJsonObject
            val modules = json.get("modules")?.takeIf { it.isJsonArray }?.asJsonArray
            if (modules != null) {
                modules.mapNotNullTo(linkedSetOf()) { element ->
                    element.takeIf { it.isJsonPrimitive }?.asString
                }
            } else {
                listOfNotNull(json.get("module")?.takeIf { it.isJsonPrimitive }?.asString).toSet()
            }
        }.getOrDefault(emptySet())
    }

    private companion object {
        const val PREFIX = "clickgui.panel."
        const val SELECTION_KEY = "clickgui.selected"
    }
}
