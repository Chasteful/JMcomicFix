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
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

@Suppress("detekt:TooManyFunctions")
internal class ClickGuiNativeScreen(private val parent: Screen? = null) : Screen(Component.literal("ClickGUI")) {
    private val input = ClickGuiNativeInput()
    private val settings = ClickGuiNativeSettings(this, input)
    private val globalSettings = GlobalSettings(settings, input)
    private val panels = ClickGuiNativePanels(DESIGN_SCALE)
    private val panelController = ClickGuiNativePanelController(
        panels = panels,
        input = input,
        settings = settings,
        virtualWidth = { virtualWidth },
        virtualHeight = { virtualHeight },
        resetSearch = { resetSearch() },
    )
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
        panelController.flush()
        mc.gui.setScreen(parent)
    }

    override fun removed() {
        panelController.flush()
        mc.textInputManager().stopTextInput(this)
        super.removed()
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        input.reset()
        input.scale = renderScale
        val pose = graphics.pose()
        pose.pushMatrix()
        pose.scale(renderScale, renderScale)
        try {
            panelController.drawBackdrop(graphics)
            panelController.draw(graphics)
            drawTabs(graphics)
            drawSearch(graphics)
            globalSettings.draw(graphics, virtualWidth, virtualHeight)
        } finally {
            pose.popMatrix()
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
        ClickGuiNativeStyle.scrollbar(graphics, viewport.right + 5.5f, viewport.right + 6.6f, viewport,
            searchScroll, searchContentHeight)
    }

    private fun searchResults(): List<ClientModule> {
        val term = search.trim()
        if (term.isEmpty()) {
            return emptyList()
        }
        return ModuleManager.filter { !it.hidden && it.name.contains(term, ignoreCase = true) }
            .sortedBy { it.name.lowercase() }
    }

    private fun locateModule(module: ClientModule) {
        resetSearch()
        cancelEditor()
        panelController.locateModule(module)
    }

    private fun resetSearch() {
        search = ""
        searchScroll = 0f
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
        val panel = panelController.panelAt(x, y)
        if (panel != null) {
            if (panel.expanded && panel.viewport.contains(x, y)) {
                panelController.scroll(panel, verticalAmount)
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

    internal companion object {
        const val DESIGN_SCALE = 0.45f
    }
}
