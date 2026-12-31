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

import com.mojang.blaze3d.platform.InputConstants
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategory
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.MouseButtonEvent
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

@Suppress("detekt:TooManyFunctions")
internal class ClickGuiNativePanelController(
    private val panels: ClickGuiNativePanels,
    private val input: ClickGuiNativeInput,
    private val settings: ClickGuiNativeSettings,
    private val virtualWidth: () -> Float,
    private val virtualHeight: () -> Float,
    private val resetSearch: () -> Unit,
) {
    private val expandedModules: MutableSet<ClientModule> =
        panels.restoredSelections.mapNotNullTo(linkedSetOf()) { name ->
            ModuleManager.firstOrNull { it.name == name }
                ?.takeIf { panels[it.category].expanded }
        }
    private var layoutChanged = false
    private var draggedPanel: ClickGuiNativePanel? = null
    private var panelDragStartX = 0.0
    private var panelDragStartY = 0.0
    private var panelDragOriginX = 0f
    private var panelDragOriginY = 0f
    private var panelDragging = false
    private var showGrid = false

    fun flush() {
        if (!layoutChanged) {
            return
        }
        layoutChanged = false
        panels.flush()
    }

    private fun savePanel(panel: ClickGuiNativePanel) {
        panels.store(panel)
        layoutChanged = true
    }

    fun drawBackdrop(graphics: GuiGraphicsExtractor) {
        ClickGuiNativeStyle.rect(graphics, 0f, 0f, virtualWidth(), virtualHeight(),
            ClickGuiNativeStyle.overlay, 0f)
        if (showGrid) {
            drawGrid(graphics)
        }
    }

    private fun drawGrid(graphics: GuiGraphicsExtractor) {
        val step = ModuleClickGui.Snapping.gridSize * ClickGuiNativeScreen.DESIGN_SCALE
        var x = 0f
        while (x < virtualWidth()) {
            ClickGuiNativeStyle.rect(graphics, x, 0f, x + ClickGuiNativeScreen.DESIGN_SCALE, virtualHeight(),
                ClickGuiNativeStyle.grid, 0f)
            x += step
        }
        var y = 0f
        while (y < virtualHeight()) {
            ClickGuiNativeStyle.rect(graphics, 0f, y, virtualWidth(), y + ClickGuiNativeScreen.DESIGN_SCALE,
                ClickGuiNativeStyle.grid, 0f)
            y += step
        }
    }

    fun draw(graphics: GuiGraphicsExtractor) {
        for (panel in panels.ordered) {
            drawCategoryPanel(graphics, panel)
        }
    }

    private fun drawCategoryPanel(
        graphics: GuiGraphicsExtractor,
        panel: ClickGuiNativePanel,
    ) {
        clampPanel(panel)
        val entry = panel.category
        val left = panel.left
        val top = panel.top
        val right = left + PANEL_WIDTH
        val expanded = panel.expanded
        val headerBottom = top + PANEL_HEADER_HEIGHT
        val bodyHeight = panelBodyHeight(panel)
        val bottom = headerBottom + bodyHeight
        ClickGuiNativeStyle.rect(graphics, left - 1f, top + 1.5f, right + 1f, bottom + 2f,
            ClickGuiNativeStyle.shadow, 4f)
        if (expanded) {
            ClickGuiNativeStyle.rect(graphics, left, top, right, bottom, ClickGuiNativeStyle.panelBody, 4f)
        }
        ClickGuiNativeStyle.rect(graphics, left, top, right, headerBottom, ClickGuiNativeStyle.panelHeader, 4f)
        ClickGuiNativeStyle.label(graphics, entry.tag, left + 11.25f, top + 5.4f, ClickGuiNativeStyle.text, 1.05f,
            right - left - 30f)
        drawExpandIcon(graphics, right - 8.5f, top + 10f, expanded)
        ClickGuiNativeStyle.rect(graphics, left + 1f, headerBottom - 1f, right - 1f, headerBottom,
            ClickGuiNativeStyle.accent, 0.5f)
        input.add(ClickGuiNativeHotzone(
            ClickGuiNativeRect(left, top, right, headerBottom),
            onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    beginPanelDrag(panel, event)
                }
            },
            onDrag = { event -> dragPanel(panel, event) },
            onRelease = { endPanelDrag(panel) },
        ))
        if (expanded && bodyHeight > 0f) {
            val viewport = ClickGuiNativeRect(left, headerBottom, right, bottom)
            panel.viewport = viewport
            input.add(ClickGuiNativeHotzone(viewport, onPress = { }))
            drawModuleList(graphics, modulesIn(entry), viewport, panel)
        } else {
            panel.viewport = ClickGuiNativeRect(0f, 0f, 0f, 0f)
            panel.contentHeight = 0f
        }
    }

    private fun panelBodyHeight(panel: ClickGuiNativePanel): Float {
        if (!panel.expanded) {
            return 0f
        }
        val headerBottom = panel.top + PANEL_HEADER_HEIGHT
        val maxHeight = min(virtualHeight() * ModuleClickGui.length / 100f,
            max(0f, virtualHeight() - 9f - headerBottom))
        if (panel.contentHeight > 0f) {
            return min(panel.contentHeight, maxHeight)
        }
        return if (modulesIn(panel.category).isEmpty()) 0f else maxHeight
    }

    private fun drawExpandIcon(graphics: GuiGraphicsExtractor, centerX: Float, centerY: Float, expanded: Boolean) {
        ClickGuiNativeStyle.rect(graphics, centerX - 2.7f, centerY - 0.45f, centerX + 2.7f, centerY + 0.45f,
            ClickGuiNativeStyle.text, 0.45f)
        if (!expanded) {
            ClickGuiNativeStyle.rect(graphics, centerX - 0.45f, centerY - 2.7f, centerX + 0.45f, centerY + 2.7f,
                ClickGuiNativeStyle.text, 0.45f)
        }
    }

    private fun drawModuleList(
        graphics: GuiGraphicsExtractor,
        modules: List<ClientModule>,
        body: ClickGuiNativeRect,
        panel: ClickGuiNativePanel,
    ) {
        val rowHeight = 19f
        val scroll = if (panel.contentHeight > 0f) {
            panel.scrollTop.coerceIn(0f, max(0f, panel.contentHeight - body.height))
        } else {
            panel.scrollTop.coerceAtLeast(0f)
        }
        graphics.enableScissor(body.left.toInt(), body.top.toInt(), body.right.toInt(), body.bottom.toInt())
        try {
            input.withClip(body) {
                var cursorY = body.top - scroll
                for (module in modules) {
                    if (cursorY + rowHeight > body.top && cursorY < body.bottom) {
                        val hit = ClickGuiNativeRect(body.left, max(cursorY, body.top), body.right,
                            min(cursorY + rowHeight, body.bottom))
                        drawModuleRow(graphics, module, cursorY, rowHeight, body, hit)
                    }
                    cursorY += rowHeight
                    if (module in expandedModules) {
                        cursorY = settings.draw(graphics, module, body.left + 6f, cursorY, body.width - 12f)
                    }
                }
                panel.contentHeight = cursorY - (body.top - scroll)
            }
        } finally {
            graphics.disableScissor()
        }
        panel.scrollTop = scroll.coerceIn(0f, max(0f, panel.contentHeight - body.height))
        ClickGuiNativeStyle.scrollbar(graphics, body.right - 3.4f, body.right - 2.4f, body,
            panel.scrollTop, panel.contentHeight)
    }

    private fun drawModuleRow(
        graphics: GuiGraphicsExtractor,
        module: ClientModule,
        rowTop: Float,
        rowHeight: Float,
        body: ClickGuiNativeRect,
        hit: ClickGuiNativeRect,
    ) {
        val isSelected = module in expandedModules
        val hasSettings = module.inner.any { it !== module.enabledValue && it.visibleCondition.asBoolean }
        if (isSelected) {
            ClickGuiNativeStyle.rect(graphics, body.left + 4f, rowTop + 1f, body.right - 4f, rowTop + rowHeight - 1f,
                ClickGuiNativeStyle.accentSoft, 3f)
        }
        val nameColor = if (module.enabled) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.dimmed
        val maxWidth = body.width - 24f - (if (hasSettings) 9f else 0f)
        ClickGuiNativeStyle.centeredLabel(graphics, module.name, (body.left + body.right) / 2f, rowTop + 4.7f,
            nameColor, 1.05f, maxWidth)
        if (hasSettings) {
            val arrowColor = if (isSelected) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.muted
            ClickGuiNativeStyle.label(graphics, if (isSelected) "v" else ">", body.right - 12f, rowTop + 5f,
                arrowColor, 0.8f)
        }
        input.add(ClickGuiNativeHotzone(hit, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                toggleSelected(module)
            } else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                module.enabled = !module.enabled
            }
        }))
    }

    private fun modulesIn(entry: ModuleCategory): List<ClientModule> =
        ModuleManager.filter { it.category == entry && !it.hidden }

    private fun toggleCategory(panel: ClickGuiNativePanel) {
        panel.expanded = !panel.expanded
        if (!panel.expanded) {
            val removed = expandedModules.filter { it.category == panel.category }
            if (removed.isNotEmpty()) {
                expandedModules.removeAll(removed.toSet())
                panels.storeSelection(expandedModules.map { it.name })
                settings.reset()
            }
        }
        savePanel(panel)
        resetSearch()
    }

    private fun beginPanelDrag(panel: ClickGuiNativePanel, event: MouseButtonEvent) {
        panels.raise(panel)
        savePanel(panel)
        draggedPanel = panel
        panelDragStartX = event.x()
        panelDragStartY = event.y()
        panelDragOriginX = panel.left
        panelDragOriginY = panel.top
        panelDragging = false
        showGrid = ModuleClickGui.Snapping.enabled
    }

    private fun dragPanel(panel: ClickGuiNativePanel, event: MouseButtonEvent) {
        if (draggedPanel !== panel) {
            return
        }
        val deltaX = event.x() - panelDragStartX
        val deltaY = event.y() - panelDragStartY
        if (!panelDragging) {
            panelDragging = abs(deltaX) > 2.5 || abs(deltaY) > 2.5
        }
        if (!panelDragging) {
            return
        }
        panel.left = panelDragOriginX + deltaX.toFloat()
        panel.top = panelDragOriginY + deltaY.toFloat()
        snapPanel(panel)
        panel.left = panel.left.coerceIn(0f, max(0f, virtualWidth() - PANEL_WIDTH))
        panel.top = panel.top.coerceIn(0f,
            max(0f, virtualHeight() - 9f - PANEL_HEADER_HEIGHT - PANEL_MIN_BODY_HEIGHT))
        savePanel(panel)
    }

    private fun snapPanel(panel: ClickGuiNativePanel) {
        if (!ModuleClickGui.Snapping.enabled || InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)) {
            return
        }
        val grid = ModuleClickGui.Snapping.gridSize * ClickGuiNativeScreen.DESIGN_SCALE
        panel.left = round(panel.left / grid) * grid
        panel.top = round(panel.top / grid) * grid
    }

    private fun endPanelDrag(panel: ClickGuiNativePanel) {
        if (draggedPanel !== panel) {
            return
        }
        val moved = panelDragging
        draggedPanel = null
        panelDragging = false
        showGrid = false
        if (!moved) {
            toggleCategory(panel)
        }
    }

    private fun clampPanel(panel: ClickGuiNativePanel) {
        val left = panel.left.coerceIn(0f, max(0f, virtualWidth() - PANEL_WIDTH))
        val top = panel.top.coerceIn(0f,
            max(0f, virtualHeight() - 9f - PANEL_HEADER_HEIGHT - PANEL_MIN_BODY_HEIGHT))
        if (left != panel.left || top != panel.top) {
            panel.left = left
            panel.top = top
            savePanel(panel)
        }
    }

    fun panelAt(x: Double, y: Double): ClickGuiNativePanel? = panels.ordered.lastOrNull { panel ->
        val bottom = if (panel.expanded) {
            max(panel.viewport.bottom, panel.top + PANEL_HEADER_HEIGHT)
        } else {
            panel.top + PANEL_HEADER_HEIGHT
        }
        x >= panel.left && x < panel.left + PANEL_WIDTH && y >= panel.top && y < bottom
    }

    fun scroll(panel: ClickGuiNativePanel, verticalAmount: Double) {
        panel.scrollTop = (panel.scrollTop - verticalAmount.toFloat() * 16f)
            .coerceIn(0f, max(0f, panel.contentHeight - panel.viewport.height))
        savePanel(panel)
    }

    private fun toggleSelected(module: ClientModule) {
        if (!expandedModules.add(module)) {
            expandedModules.remove(module)
        }
        panels.storeSelection(expandedModules.map { it.name })
        val panel = panels[module.category]
        panel.contentHeight = 0f
        savePanel(panel)
        settings.reset()
    }

    fun locateModule(module: ClientModule) {
        val panel = panels[module.category]
        if (!panel.expanded) {
            panel.expanded = true
        }
        panels.raise(panel)
        expandedModules.add(module)
        panels.storeSelection(expandedModules.map { it.name })
        val index = modulesIn(module.category).indexOf(module)
        panel.scrollTop = max(0, index) * 19f
        panel.contentHeight = 0f
        savePanel(panel)
        settings.reset()
        input.cancel()
    }

    private companion object {
        const val PANEL_WIDTH = 112.5f
        const val PANEL_HEADER_HEIGHT = 20f
        const val PANEL_MIN_BODY_HEIGHT = 57f
    }
}
