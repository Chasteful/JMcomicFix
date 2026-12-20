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
import net.ccbluex.liquidbounce.features.global.GlobalManager
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeInput
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.max
import kotlin.math.min

internal class GlobalSettings(
    private val settings: ClickGuiNativeSettings,
    private val input: ClickGuiNativeInput,
) {
    var isOpen = false
        private set
    private var scroll = 0f
    private var contentHeight = 0f
    private var viewport = ClickGuiNativeRect(0f, 0f, 0f, 0f)

    fun toggle() {
        isOpen = !isOpen
        scroll = 0f
    }

    fun close() {
        if (!isOpen) return
        isOpen = false
        settings.reset()
    }

    fun scroll(verticalAmount: Double, mouseX: Double, mouseY: Double): Boolean {
        if (!isOpen) return false
        if (viewport.contains(mouseX, mouseY)) {
            scroll = (scroll - verticalAmount.toFloat() * 16f)
                .coerceIn(0f, max(0f, contentHeight - viewport.height))
        }
        return true
    }

    fun draw(graphics: GuiGraphicsExtractor, screenWidth: Float, screenHeight: Float) {
        if (!isOpen) {
            return
        }
        val panelWidth = min(300f, screenWidth - 20f)
        val panelHeight = min(360f, screenHeight - 72f)
        val panel = ClickGuiNativeRect((screenWidth - panelWidth) / 2f, 62f,
            (screenWidth + panelWidth) / 2f, 62f + panelHeight)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(0f, 0f, screenWidth, screenHeight), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) close()
        }))
        ClickGuiNativeStyle.rect(graphics, panel.left - 1f, panel.top + 1.5f, panel.right + 1f,
            panel.bottom + 2f, ClickGuiNativeStyle.shadow, 6f)
        ClickGuiNativeStyle.rect(graphics, panel.left, panel.top, panel.right, panel.bottom,
            ClickGuiNativeStyle.panelBody, 6f, ClickGuiNativeStyle.border)
        ClickGuiNativeStyle.rect(graphics, panel.left, panel.top, panel.right, panel.top + 24f,
            ClickGuiNativeStyle.panelHeader, 6f)
        ClickGuiNativeStyle.label(graphics, "Global Settings", panel.left + 10f, panel.top + 6.4f,
            ClickGuiNativeStyle.text, 1f, panelWidth - 40f)
        val close = ClickGuiNativeRect(panel.right - 24f, panel.top, panel.right, panel.top + 24f)
        ClickGuiNativeStyle.centeredLabel(graphics, "x", panel.right - 12f, panel.top + 6.4f,
            ClickGuiNativeStyle.muted, 0.9f, 14f)
        input.add(ClickGuiNativeHotzone(panel, onPress = { }))
        input.add(ClickGuiNativeHotzone(close, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) close()
        }))
        val body = ClickGuiNativeRect(panel.left + 1f, panel.top + 25f, panel.right - 1f, panel.bottom - 1f)
        viewport = body
        scroll = scroll.coerceIn(0f, max(0f, contentHeight - body.height))
        graphics.enableScissor(body.left.toInt(), body.top.toInt(), body.right.toInt(), body.bottom.toInt())
        try {
            input.withClip(body) {
                val bottom = settings.drawGroup(graphics, GlobalManager, body.left + 6f,
                    body.top - scroll, body.width - 12f)
                contentHeight = max(body.height, bottom - body.top + scroll)
            }
        } finally {
            graphics.disableScissor()
        }
        scroll = scroll.coerceIn(0f, max(0f, contentHeight - body.height))
        drawScrollbar(graphics, body)
    }

    private fun drawScrollbar(graphics: GuiGraphicsExtractor, body: ClickGuiNativeRect) {
        val maxScroll = contentHeight - body.height
        if (maxScroll <= 0f) return
        val thumbHeight = max(16f, body.height * body.height / contentHeight)
        val thumbTop = body.top + scroll / maxScroll * (body.height - thumbHeight)
        ClickGuiNativeStyle.rect(graphics, body.right - 3f, thumbTop, body.right - 1f,
            thumbTop + thumbHeight, ClickGuiNativeStyle.muted, 0.8f)
    }
}
