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
import net.ccbluex.liquidbounce.config.types.CurveValue
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.ccbluex.liquidbounce.render.drawLines
import net.ccbluex.liquidbounce.render.getBounds
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.MouseButtonEvent
import org.joml.Vector2f

@Suppress("TooManyFunctions")
internal class CurveSetting(settings: ClickGuiNativeSettings) : Setting(settings) {
    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val curve = value as? CurveValue ?: return y + 22f
        val isOpen = settings.isExpanded(curve)
        val bottom = header(graphics, curve, x, y, width - 12f, "${curve.get().size} points")
        drawArrow(graphics, x + width, y + 4.7f, isOpen)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(x, y, x + width, bottom), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                settings.toggleExpanded(curve)
            }
        }))
        if (!isOpen) return y + 21f
        val graph = ClickGuiNativeRect(x, y + 21f, x + width, y + 91f)
        drawGraph(graphics, curve, graph)
        input.add(ClickGuiNativeHotzone(graph,
            onPress = { event -> press(curve, graph, event) },
            onDrag = { event -> drag(curve, graph, event) },
            onRelease = { settings.curveDragIndex = null }))
        return y + 97f
    }

    private fun drawGraph(graphics: GuiGraphicsExtractor, curve: CurveValue, graph: ClickGuiNativeRect) {
        ClickGuiNativeStyle.rect(graphics, graph.left, graph.top, graph.right, graph.bottom,
            ClickGuiNativeStyle.panelAlt, 5f, ClickGuiNativeStyle.border)
        val inner = inner(graph)
        val middleX = (inner.left + inner.right) * 0.5f
        val middleY = (inner.top + inner.bottom) * 0.5f
        ClickGuiNativeStyle.rect(graphics, middleX, inner.top, middleX + 1f, inner.bottom,
            ClickGuiNativeStyle.track, 0f)
        ClickGuiNativeStyle.rect(graphics, inner.left, middleY, inner.right, middleY + 1f,
            ClickGuiNativeStyle.track, 0f)
        drawCurveLines(graphics, curve, inner)
        val points = curve.get()
        for (index in points.indices) {
            val screenX = toScreenX(curve, inner, points[index].x)
            val screenY = toScreenY(curve, inner, points[index].y)
            val active = settings.curveDragIndex == index
            val color = if (active) ClickGuiNativeStyle.text else ClickGuiNativeStyle.accent
            val radius = if (active) 5f else 4f
            ClickGuiNativeStyle.rect(graphics, screenX - radius, screenY - radius,
                screenX + radius, screenY + radius, color, 2f)
        }
    }

    private fun drawCurveLines(graphics: GuiGraphicsExtractor, curve: CurveValue, inner: ClickGuiNativeRect) {
        val points = curve.get()
        if (points.size < 2) return
        val segments = FloatArray((points.size - 1) * 4)
        for (index in 0 until points.size - 1) {
            val first = points[index]
            val second = points[index + 1]
            val offset = index * 4
            segments[offset] = toScreenX(curve, inner, first.x)
            segments[offset + 1] = toScreenY(curve, inner, first.y)
            segments[offset + 2] = toScreenX(curve, inner, second.x)
            segments[offset + 3] = toScreenY(curve, inner, second.y)
        }
        graphics.drawLines(
            segments,
            ClickGuiNativeStyle.accent.argb,
            graphics.getBounds(inner.left, inner.top, inner.right, inner.bottom),
        )
    }

    private fun press(curve: CurveValue, graph: ClickGuiNativeRect, event: MouseButtonEvent) {
        val inner = inner(graph)
        val nearest = nearestPoint(curve, inner, event.x(), event.y())
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            removePoint(curve, nearest)
            settings.curveDragIndex = null
            return
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return
        if (nearest >= 0) {
            settings.curveDragIndex = nearest
            return
        }
        if (curve.get().size < 32) addPoint(curve, inner, event)
    }

    private fun drag(curve: CurveValue, graph: ClickGuiNativeRect, event: MouseButtonEvent) {
        val index = settings.curveDragIndex ?: return
        val inner = inner(graph)
        val points = copyPoints(curve)
        val point = points.getOrNull(index) ?: return
        point.x = fromScreenX(curve, inner, event.x().toFloat())
        point.y = fromScreenY(curve, inner, event.y().toFloat())
        curve.set(points)
    }

    private fun addPoint(curve: CurveValue, inner: ClickGuiNativeRect, event: MouseButtonEvent) {
        val points = copyPoints(curve)
        points.add(Vector2f(
            fromScreenX(curve, inner, event.x().toFloat()),
            fromScreenY(curve, inner, event.y().toFloat()),
        ))
        curve.set(points)
        settings.curveDragIndex = points.lastIndex
    }

    private fun removePoint(curve: CurveValue, index: Int) {
        if (index < 0 || curve.get().size <= 2) return
        val points = copyPoints(curve)
        points.removeAt(index)
        curve.set(points)
    }

    private fun nearestPoint(curve: CurveValue, inner: ClickGuiNativeRect, mouseX: Double, mouseY: Double): Int {
        var nearest = -1
        var nearestDistance = 12.0 * 12.0
        for (index in curve.get().indices) {
            val point = curve.get()[index]
            val dx = toScreenX(curve, inner, point.x) - mouseX
            val dy = toScreenY(curve, inner, point.y) - mouseY
            val distance = dx * dx + dy * dy
            if (distance <= nearestDistance) {
                nearest = index
                nearestDistance = distance
            }
        }
        return nearest
    }

    private fun copyPoints(curve: CurveValue): MutableList<Vector2f> =
        curve.get().mapTo(mutableListOf()) { Vector2f(it.x, it.y) }

    private fun inner(graph: ClickGuiNativeRect): ClickGuiNativeRect =
        ClickGuiNativeRect(graph.left + 8f, graph.top + 8f, graph.right - 8f, graph.bottom - 8f)

    private fun toScreenX(curve: CurveValue, inner: ClickGuiNativeRect, value: Float): Float =
        inner.left + ratio(value, curve.xAxis.range.start, curve.xAxis.range.endInclusive) * inner.width

    private fun toScreenY(curve: CurveValue, inner: ClickGuiNativeRect, value: Float): Float =
        inner.bottom - ratio(value, curve.yAxis.range.start, curve.yAxis.range.endInclusive) * inner.height

    private fun fromScreenX(curve: CurveValue, inner: ClickGuiNativeRect, screenX: Float): Float {
        val ratio = ((screenX - inner.left) / inner.width).coerceIn(0f, 1f)
        return curve.xAxis.range.start + ratio * (curve.xAxis.range.endInclusive - curve.xAxis.range.start)
    }

    private fun fromScreenY(curve: CurveValue, inner: ClickGuiNativeRect, screenY: Float): Float {
        val ratio = ((inner.bottom - screenY) / inner.height).coerceIn(0f, 1f)
        return curve.yAxis.range.start + ratio * (curve.yAxis.range.endInclusive - curve.yAxis.range.start)
    }

    private fun ratio(value: Float, start: Float, end: Float): Float {
        val span = end - start
        return if (span == 0f) 0f else ((value - start) / span).coerceIn(0f, 1f)
    }
}
