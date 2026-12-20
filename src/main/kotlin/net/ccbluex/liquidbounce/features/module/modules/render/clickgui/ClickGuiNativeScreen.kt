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
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategory
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.features.module.modules.render.ModuleClickGui
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.GlobalSettings
import net.ccbluex.liquidbounce.utils.client.mc
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

@Suppress("detekt:TooManyFunctions")
internal class ClickGuiNativeScreen(private val parent: Screen? = null) : Screen(Component.literal("ClickGUI")) {
    private val input = ClickGuiNativeInput()
    private val settings = ClickGuiNativeSettings(this, input)
    private val globalSettings = GlobalSettings(settings, input)
    private val panels = ClickGuiNativePanels(DESIGN_SCALE)

    private val expandedModules: MutableSet<ClientModule> =
        panels.restoredSelections.mapNotNullTo(linkedSetOf()) { name ->
            ModuleManager.firstOrNull {it.name == name }
                ?.takeIf { panels[it.category].expanded }
        }
    private var layoutChanged = false
    private val panelWidth = 112.5f
    private val panelHeaderHeight = 20f
    private val panelMinBodyHeight = 57f
    private var draggedPanel: ClickGuiNativePanel? = null
    private var panelDragStartX = 0.0
    private var panelDragStartY = 0.0
    private var panelDragOriginX = 0f
    private var panelDragOriginY = 0f
    private var panelDragging = false
    private var showGrid = false
    private var search = ""
    private var searchEditorActive = false
    private var searchScroll = 0f
    private var searchContentHeight = 0f
    private var searchViewport = ClickGuiNativeRect(0f, 0f, 0f, 0f)
    private var searchField = ClickGuiNativeRect(0f, 0f, 0f, 0f)
    private var searchPopup = ClickGuiNativeRect(0f, 0f, 0f, 0f)

    private var editor: ClickGuiNativeTextEditor? = null

    internal var editingValue: Value<*>? = null
        private set

    internal val editorText: String
        get() = editor?.value.orEmpty()

    override fun isPauseScreen() = false

    override fun added() {
        super.added()
        if (ModuleClickGui.searchBarAutoFocus) {
            beginSearchEditor()
        }
    }

    private val resolutionCoefficient: Float
        get() {
            val windowWidth = mc.window.width.toFloat()
            val windowHeight = mc.window.height.toFloat()
            var ratio = min(windowWidth / 1920f, windowHeight / 1080f)
            if (windowWidth / windowHeight < 2f) {
                ratio = max(ratio, 0.45f)
            }
            return min(1f, max(0.1337f, ratio))
        }

    private val renderScale: Float
        get() = ModuleClickGui.scale * resolutionCoefficient / (mc.window.guiScale * DESIGN_SCALE)

    private val virtualWidth: Float
        get() = width / renderScale

    private val virtualHeight: Float
        get() = height / renderScale

    override fun onClose() {
        flushLayout()
        mc.gui.setScreen(parent)
    }

    override fun removed() {
        flushLayout()
        mc.textInputManager().stopTextInput(this)
        super.removed()
    }

    private fun flushLayout() {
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

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        input.reset()
        input.scale = renderScale
        val pose = graphics.pose()
        pose.pushMatrix()
        pose.scale(renderScale, renderScale)
        try {
            drawBackdrop(graphics)
            drawPanels(graphics)
            drawTabs(graphics)
            drawSearch(graphics)
            globalSettings.draw(graphics, virtualWidth, virtualHeight)
        } finally {
            pose.popMatrix()
        }
    }

    private fun drawBackdrop(graphics: GuiGraphicsExtractor) {
        ClickGuiNativeStyle.rect(graphics, 0f, 0f, virtualWidth, virtualHeight,
            ClickGuiNativeStyle.overlay, 0f)
        if (showGrid) {
            drawGrid(graphics)
        }
    }

    private fun drawGrid(graphics: GuiGraphicsExtractor) {
        val step = ModuleClickGui.Snapping.gridSize * DESIGN_SCALE
        var x = 0f
        while (x < virtualWidth) {
            ClickGuiNativeStyle.rect(graphics, x, 0f, x + DESIGN_SCALE, virtualHeight,
                ClickGuiNativeStyle.grid, 0f)
            x += step
        }
        var y = 0f
        while (y < virtualHeight) {
            ClickGuiNativeStyle.rect(graphics, 0f, y, virtualWidth, y + DESIGN_SCALE,
                ClickGuiNativeStyle.grid, 0f)
            y += step
        }
    }

    private fun drawTabs(graphics: GuiGraphicsExtractor) {
        val label = "ClickGUI"
        val scale = 1.05f
        val horizontalPadding = 6.3f
        val verticalPadding = 2.7f
        val buttonWidth = ClickGuiNativeStyle.width(label, scale) + horizontalPadding * 2f
        val buttonHeight = ClickGuiNativeStyle.height(scale) + verticalPadding * 2f
        val totalButtonWidth = buttonWidth + horizontalPadding * 2f
        val globalLabel = "Global"
        val globalScale = 0.9f
        val globalWidth = ClickGuiNativeStyle.width(globalLabel, globalScale) + horizontalPadding * 2f
        val gap = 4f
        val left = (virtualWidth - totalButtonWidth - gap - globalWidth) / 2f
        val top = 6.5f
        val right = left + totalButtonWidth
        val bottom = top + buttonHeight + verticalPadding * 2f
        ClickGuiNativeStyle.rect(graphics, left, top + 1.5f, right, bottom + 1.5f,
            ClickGuiNativeStyle.shadow, 10f)
        ClickGuiNativeStyle.rect(graphics, left, top, right, bottom, ClickGuiNativeStyle.panelHeader, 10f)
        ClickGuiNativeStyle.rect(graphics, left + horizontalPadding, top + verticalPadding,
            right - horizontalPadding, bottom - verticalPadding, ClickGuiNativeStyle.accentSoft, 8f,
            ClickGuiNativeStyle.accent, 0.8f)
        ClickGuiNativeStyle.label(graphics, label, left + horizontalPadding * 2f, top + verticalPadding * 2f,
            ClickGuiNativeStyle.text, scale)
        val globalLeft = right + gap
        val globalRight = globalLeft + globalWidth
        ClickGuiNativeStyle.rect(graphics, globalLeft, top + 1.5f, globalRight, bottom + 1.5f,
            ClickGuiNativeStyle.shadow, 10f)
        ClickGuiNativeStyle.rect(graphics, globalLeft, top, globalRight, bottom,
            if (globalSettings.isOpen) ClickGuiNativeStyle.accentSoft else ClickGuiNativeStyle.panelHeader, 10f,
            if (globalSettings.isOpen) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.border, 0.8f)
        ClickGuiNativeStyle.centeredLabel(graphics, globalLabel, (globalLeft + globalRight) / 2f,
            top + (bottom - top - ClickGuiNativeStyle.height(globalScale)) / 2f,
            ClickGuiNativeStyle.text, globalScale, globalWidth - 8f)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(globalLeft, top, globalRight, bottom),
            onPress = { event ->
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                    input.cancel()
                    globalSettings.toggle()
                }
            }))
    }

    private fun drawSearch(graphics: GuiGraphicsExtractor) {
        val searchWidth = min(270f, virtualWidth - 18f)
        val bounds = ClickGuiNativeRect((virtualWidth - searchWidth) / 2f, 31.5f,
            (virtualWidth + searchWidth) / 2f, 54f)
        searchField = bounds
        val active = searchEditorActive || search.isNotEmpty()
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top + 1.5f, bounds.right, bounds.bottom + 1.5f,
            ClickGuiNativeStyle.shadow, 9f)
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom,
            ClickGuiNativeStyle.panelHeader, 9f,
            if (searchEditorActive) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.border, 0.8f)
        val shown = when {
            searchEditorActive -> editorText + "_"
            search.isEmpty() -> "Search"
            else -> search
        }
        val color = if (active) ClickGuiNativeStyle.text else ClickGuiNativeStyle.hint
        ClickGuiNativeStyle.label(graphics, shown, bounds.left + 11.25f, bounds.top + 6.3f, color, 1.05f,
            bounds.width - 22.5f)
        input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                beginSearchEditor()
            }
        }))
        if (search.isNotEmpty()) {
            drawSearchResults(graphics, bounds)
        } else {
            searchPopup = ClickGuiNativeRect(0f, 0f, 0f, 0f)
        }
    }

    private fun drawSearchResults(graphics: GuiGraphicsExtractor, field: ClickGuiNativeRect) {
        val results = searchResults()
        val rowHeight = 18f
        val viewportHeight = min(112.5f, max(1, results.size) * rowHeight)
        val viewportTop = field.bottom + 2.25f
        val popupTop = field.bottom - 4f
        val popupBottom = viewportTop + viewportHeight + 2.25f
        val popup = ClickGuiNativeRect(field.left, popupTop, field.right, popupBottom)
        searchPopup = popup
        searchContentHeight = results.size * rowHeight
        searchViewport = ClickGuiNativeRect(field.left + 11.25f, viewportTop, field.right - 11.25f,
            viewportTop + viewportHeight)
        ClickGuiNativeStyle.rect(graphics, popup.left, popup.top + 1.5f, popup.right, popup.bottom + 1.5f,
            ClickGuiNativeStyle.shadow, 10f)
        ClickGuiNativeStyle.rect(graphics, popup.left, popup.top, popup.right, popup.bottom,
            ClickGuiNativeStyle.panelHeader, 10f)
        input.add(ClickGuiNativeHotzone(popup, onPress = { }))
        searchScroll = searchScroll.coerceIn(0f, max(0f, searchContentHeight - searchViewport.height))
        drawSearchRows(graphics, results, rowHeight)
    }

    private fun drawSearchRows(
        graphics: GuiGraphicsExtractor,
        results: List<ClientModule>,
        rowHeight: Float,
    ) {
        val viewport = searchViewport
        graphics.enableScissor(viewport.left.toInt(), viewport.top.toInt(),
            viewport.right.toInt(), viewport.bottom.toInt())
        try {
            if (results.isEmpty()) {
                ClickGuiNativeStyle.label(graphics, "No modules found", viewport.left, viewport.top + 4.3f,
                    ClickGuiNativeStyle.muted, 0.95f, viewport.width)
                return
            }
            val first = floor(searchScroll / rowHeight).toInt().coerceAtLeast(0)
            for (index in first until results.size) {
                val rowTop = viewport.top + index * rowHeight - searchScroll
                if (rowTop >= viewport.bottom) {
                    break
                }
                if (rowTop + rowHeight <= viewport.top) {
                    continue
                }
                val module = results[index]
                val color = if (module.enabled) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.dimmed
                ClickGuiNativeStyle.label(graphics, module.name, viewport.left, rowTop + 4.3f, color, 0.95f,
                    viewport.width)
                val hitTop = max(rowTop, viewport.top)
                val hitBottom = min(rowTop + rowHeight, viewport.bottom)
                input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(viewport.left - 5f, hitTop,
                    viewport.right + 5f, hitBottom), onPress = { event ->
                    if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                        module.enabled = !module.enabled
                    } else if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                        locateModule(module)
                    }
                }))
            }
        } finally {
            graphics.disableScissor()
        }
        drawScrollbar(graphics, viewport.right + 5.5f, viewport.right + 6.6f, viewport,
            searchScroll, searchContentHeight)
    }

    private fun drawPanels(graphics: GuiGraphicsExtractor) {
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
        val right = left + panelWidth
        val expanded = panel.expanded
        val headerBottom = top + panelHeaderHeight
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
        val headerBottom = panel.top + panelHeaderHeight
        val maxHeight = min(virtualHeight * ModuleClickGui.length / 100f,
            max(0f, virtualHeight - 9f - headerBottom))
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
        drawScrollbar(graphics, body.right - 3.4f, body.right - 2.4f, body, panel.scrollTop, panel.contentHeight)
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

    private fun drawScrollbar(
        graphics: GuiGraphicsExtractor,
        left: Float,
        right: Float,
        viewport: ClickGuiNativeRect,
        scroll: Float,
        contentHeight: Float,
    ) {
        val maxScroll = contentHeight - viewport.height
        if (maxScroll <= 0f) {
            return
        }
        ClickGuiNativeStyle.rect(graphics, left, viewport.top, right, viewport.bottom,
            ClickGuiNativeStyle.border, 0.5f)
        val thumbHeight = max(16f, viewport.height * viewport.height / contentHeight)
        val thumbTop = viewport.top + scroll / maxScroll * (viewport.height - thumbHeight)
        ClickGuiNativeStyle.rect(graphics, left, thumbTop, right, thumbTop + thumbHeight,
            ClickGuiNativeStyle.muted, 0.5f)
    }

    private fun modulesIn(entry: ModuleCategory): List<ClientModule> =
        ModuleManager.filter { it.category == entry && !it.hidden }

    private fun searchResults(): List<ClientModule> {
        val term = search.trim()
        if (term.isEmpty()) {
            return emptyList()
        }
        return ModuleManager.filter { !it.hidden && it.name.contains(term, ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
    }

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
        search = ""
        searchScroll = 0f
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
        panel.left = panel.left.coerceIn(0f, max(0f, virtualWidth - panelWidth))
        panel.top = panel.top.coerceIn(0f,
            max(0f, virtualHeight - 9f - panelHeaderHeight - panelMinBodyHeight))
        savePanel(panel)
    }

    private fun snapPanel(panel: ClickGuiNativePanel) {
        if (!ModuleClickGui.Snapping.enabled || InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)) {
            return
        }
        val grid = ModuleClickGui.Snapping.gridSize * DESIGN_SCALE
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
        val left = panel.left.coerceIn(0f, max(0f, virtualWidth - panelWidth))
        val top = panel.top.coerceIn(0f, max(0f, virtualHeight - 9f - panelHeaderHeight - panelMinBodyHeight))
        if (left != panel.left || top != panel.top) {
            panel.left = left
            panel.top = top
            savePanel(panel)
        }
    }

    private fun panelAt(x: Double, y: Double): ClickGuiNativePanel? = panels.ordered.lastOrNull { panel ->
        val bottom = if (panel.expanded) {
            max(panel.viewport.bottom, panel.top + panelHeaderHeight)
        } else {
            panel.top + panelHeaderHeight
        }
        x >= panel.left && x < panel.left + panelWidth && y >= panel.top && y < bottom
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

    private fun locateModule(module: ClientModule) {
        val panel = panels[module.category]
        if (!panel.expanded) {
            panel.expanded = true
        }
        panels.raise(panel)
        expandedModules.add(module)
        panels.storeSelection(expandedModules.map { it.name })
        search = ""
        searchScroll = 0f
        cancelEditor()
        val index = modulesIn(module.category).indexOf(module)
        panel.scrollTop = max(0, index) * 19f
        panel.contentHeight = 0f
        savePanel(panel)
        settings.reset()
        input.cancel()
    }

    private fun beginSearchEditor() {
        input.cancel()
        settings.clearNumberSliderFocus()
        editingValue = null
        searchEditorActive = true
        editor = ClickGuiNativeTextEditor(search, onSubmit = { result ->
            search = result
            searchScroll = 0f
        })
        mc.textInputManager().startTextInput(this)
    }

    internal fun beginValueEditor(value: Value<*>, newEditor: ClickGuiNativeTextEditor) {
        input.cancel()
        settings.clearNumberSliderFocus()
        editingValue = value
        searchEditorActive = false
        editor = newEditor
        mc.textInputManager().startTextInput(this)
    }

    private fun updateLiveSearch() {
        if (searchEditorActive && editingValue == null && editor != null) {
            search = editorText
            searchScroll = 0f
        }
    }

    private fun submitEditor() {
        val active = editor ?: return
        endEditing()
        active.onSubmit(active.value)
    }

    private fun cancelEditor() {
        endEditing()
    }

    private fun endEditing() {
        mc.textInputManager().stopTextInput(this)
        editor = null
        editingValue = null
        searchEditorActive = false
    }

    override fun mouseClicked(click: MouseButtonEvent, doubled: Boolean): Boolean {
        if (settings.bindingCapture.captureMouse(click)) {
            return true
        }
        settings.clearNumberSliderFocus()
        val scale = renderScale
        input.scale = scale
        val x = click.x() / scale
        val y = click.y() / scale
        val overField = searchField.contains(x, y)
        val overPopup = search.isNotEmpty() && searchPopup.contains(x, y)
        if (editor != null && !(searchEditorActive && overField)) {
            submitEditor()
        }
        if (search.isNotEmpty() && !overField && !overPopup) {
            search = ""
            searchScroll = 0f
        }
        return input.press(click) || super.mouseClicked(click, doubled)
    }

    override fun mouseReleased(click: MouseButtonEvent): Boolean =
        input.release() || super.mouseReleased(click)

    override fun mouseDragged(click: MouseButtonEvent, offsetX: Double, offsetY: Double): Boolean {
        input.scale = renderScale
        return input.drag(click) || super.mouseDragged(click, offsetX, offsetY)
    }

    override fun mouseScrolled(
        mouseX: Double,
        mouseY: Double,
        horizontalAmount: Double,
        verticalAmount: Double,
    ): Boolean {
        input.scale = renderScale
        val x = mouseX / input.scale
        val y = mouseY / input.scale
        if (globalSettings.scroll(verticalAmount, x, y)) {
            return true
        }
        if (search.isNotEmpty() && searchPopup.contains(x, y)) {
            searchScroll = (searchScroll - verticalAmount.toFloat() * 16f)
                .coerceIn(0f, max(0f, searchContentHeight - searchViewport.height))
            return true
        }
        val panel = panelAt(x, y)
        if (panel != null) {
            if (panel.expanded && panel.viewport.contains(x, y)) {
                panel.scrollTop = (panel.scrollTop - verticalAmount.toFloat() * 16f)
                    .coerceIn(0f, max(0f, panel.contentHeight - panel.viewport.height))
                savePanel(panel)
            }
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
    }

    override fun keyPressed(input: KeyEvent): Boolean {
        if (editor != null) {
            handleEditorKey(input)
            return true
        }
        if (settings.bindingCapture.captureKey(input)) {
            return true
        }
        val sliderDirection = when (input.key()) {
            InputConstants.KEY_LEFT -> -1
            InputConstants.KEY_RIGHT -> 1
            else -> 0
        }
        if (sliderDirection != 0 && settings.stepFocusedNumberSlider(sliderDirection)) {
            return true
        }
        if (input.isEscape) {
            if (globalSettings.isOpen) {
                globalSettings.close()
            } else {
                onClose()
            }
            return true
        }
        if (ModuleClickGui.searchBarAutoFocus) {
            beginSearchEditor()
        }
        return super.keyPressed(input)
    }

    private fun handleEditorKey(event: KeyEvent) {
        val active = editor ?: return
        when {
            event.isEscape -> {
                val wasSearch = searchEditorActive
                cancelEditor()
                if (wasSearch) {
                    search = ""
                    searchScroll = 0f
                }
            }
            event.key() == InputConstants.KEY_RETURN -> submitEditor()
            event.key() == InputConstants.KEY_BACKSPACE -> {
                active.backspace()
                updateLiveSearch()
            }
            event.key() == InputConstants.KEY_DELETE -> {
                active.clear()
                updateLiveSearch()
            }
        }
    }

    override fun charTyped(input: CharacterEvent): Boolean {
        val active = editor
        if (active != null) {
            active.type(input.codepoint())
            updateLiveSearch()
            return true
        }
        if (settings.bindingCapture.isCapturing) {
            return true
        }
        return super.charTyped(input)
    }

    private companion object {
        const val DESIGN_SCALE = 0.45f
    }
}
