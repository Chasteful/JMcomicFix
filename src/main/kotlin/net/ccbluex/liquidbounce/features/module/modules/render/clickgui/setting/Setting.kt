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
import net.ccbluex.liquidbounce.config.types.FileValue
import net.ccbluex.liquidbounce.config.types.RangedValue
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.ValueType
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeTextEditor
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.utils.client.mc
import net.ccbluex.liquidbounce.utils.input.InputBind
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.core.Vec3i
import net.minecraft.world.phys.Vec3
import org.joml.Vector2f
import org.joml.Vector2fc
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Suppress("TooManyFunctions")
internal abstract class Setting(protected val settings: ClickGuiNativeSettings) {
    protected val input get() = settings.input
    protected val screen get() = settings.screen

    abstract fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float

    protected fun header(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
        valueText: String? = null,
        valueColor: Color4b = ClickGuiNativeStyle.muted,
        nameColor: Color4b = ClickGuiNativeStyle.text,
        arrowExpanded: Boolean? = null,
        onValueClick: (() -> Unit)? = null,
    ): Float {
        var available = width
        var right = x + width
        if (arrowExpanded != null) {
            drawArrow(graphics, x + width - 2f, y + 4.4f, arrowExpanded)
            right -= 12f
            available -= 12f
        }
        if (valueText != null) {
            val scale = 0.82f
            val valueWidth = min(ClickGuiNativeStyle.width(valueText, scale), max(0f, right - x) * 0.62f)
            ClickGuiNativeStyle.rightLabel(graphics, valueText, right, y + 4.8f, valueColor, scale, valueWidth)
            if (onValueClick != null) {
                val hit = ClickGuiNativeRect(right - max(valueWidth, 18f) - 4f, y, right, y + 18f)
                input.add(ClickGuiNativeHotzone(hit, onPress = { event ->
                    if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) onValueClick()
                }))
            }
            available -= valueWidth + 5f
        }
        ClickGuiNativeStyle.label(graphics, value.name, x, y + 3.8f, nameColor, 0.95f, max(0f, available))
        return y + 18f
    }

    protected fun button(
        graphics: GuiGraphicsExtractor,
        bounds: ClickGuiNativeRect,
        text: String,
        active: Boolean = false,
        accentFill: Boolean = false,
        activeOutline: Boolean = false,
    ) {
        val fill = if (accentFill) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.panelAlt
        val outline = when {
            accentFill -> Color4b.TRANSPARENT
            active || activeOutline -> ClickGuiNativeStyle.accent
            else -> ClickGuiNativeStyle.border
        }
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom, fill, 3f,
            outline, if (active || activeOutline) 1.2f else 1f)
        val color = if (accentFill) {
            ClickGuiNativeStyle.text
        } else if (active) {
            ClickGuiNativeStyle.text
        } else {
            ClickGuiNativeStyle.dimmed
        }
        val top = centeredTop(bounds, 0.88f)
        ClickGuiNativeStyle.label(graphics, text, bounds.left + 6f, top, color, 0.88f, bounds.width - 12f)
    }

    protected fun centeredTop(bounds: ClickGuiNativeRect, scale: Float): Float =
        bounds.top + (bounds.height - ClickGuiNativeStyle.height(scale)) / 2f

    protected fun drawArrow(
        graphics: GuiGraphicsExtractor,
        right: Float,
        top: Float,
        expanded: Boolean,
        color: Color4b = ClickGuiNativeStyle.muted,
    ) {
        ClickGuiNativeStyle.rightLabel(graphics, if (expanded) "v" else ">", right, top, color, 0.85f)
    }

    protected fun drawTrack(
        graphics: GuiGraphicsExtractor,
        left: Float,
        right: Float,
        centerY: Float,
        lower: Float,
        upper: Float,
        ranged: Boolean,
    ) {
        val top = centerY - 1.5f
        val bottom = centerY + 1.5f
        ClickGuiNativeStyle.rect(graphics, left, top, right, bottom, ClickGuiNativeStyle.track, 1.5f)
        val lowX = left + (right - left) * lower
        val highX = left + (right - left) * (if (ranged) upper else lower)
        val fillStart = if (ranged) lowX else left
        if (highX > fillStart) {
            ClickGuiNativeStyle.rect(graphics, fillStart, top, highX, bottom, ClickGuiNativeStyle.accent, 1.5f)
        }
        if (ranged) {
            drawKnob(graphics, lowX, centerY)
        }
        drawKnob(graphics, highX, centerY)
    }

    private fun drawKnob(graphics: GuiGraphicsExtractor, centerX: Float, centerY: Float) {
        ClickGuiNativeStyle.rect(graphics, centerX - 2.6f, centerY - 2.6f, centerX + 2.6f, centerY + 2.6f,
            ClickGuiNativeStyle.accent, 2.6f)
    }

    protected fun drawNumberSlider(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        ranged: RangedValue<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val raw = value.get()
        val range = raw is IntRange || raw is ClosedFloatingPointRange<*>
        val integer = raw is Int || raw is IntRange
        val currentLow = numericOf(if (raw is IntRange) raw.first else rangeStart(raw))
        val currentHigh = numericOf(if (raw is IntRange) raw.last else rangeEnd(raw))
        val rangeLow = numericOf(ranged.range.start)
        val rangeHigh = numericOf(ranged.range.endInclusive)
        val min = minOf(rangeLow, rangeHigh)
        val max = maxOf(rangeLow, rangeHigh)
        val span = (max - min).takeIf { it != 0.0 } ?: 1.0
        val lowRatio = ((currentLow - min) / span).coerceIn(0.0, 1.0).toFloat()
        val highRatio = ((currentHigh - min) / span).coerceIn(0.0, 1.0).toFloat()
        val left = x + 3f
        val right = x + width - 3f
        val centerY = y + 25f
        if (range) {
            drawTrack(graphics, left, right, centerY, lowRatio, highRatio, true)
        } else {
            drawTrack(graphics, left, right, centerY, lowRatio, highRatio, false)
        }
        val hit = ClickGuiNativeRect(x - 2f, y + 18f, x + width + 2f, y + 34f)
        var activeUpper = false
        val update: (MouseButtonEvent) -> Unit = { event ->
            val ratio = ((event.x().toFloat() - left) / (right - left)).coerceIn(0f, 1f)
            val target = min + (max - min) * ratio
            if (range) {
                applyRange(value, target, activeUpper, integer)
            } else {
                applyScalar(value, target, integer)
            }
        }
        input.add(ClickGuiNativeHotzone(hit, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                val ratio = ((event.x().toFloat() - left) / (right - left)).coerceIn(0f, 1f)
                activeUpper = range && abs(ratio - highRatio) <= abs(ratio - lowRatio)
                settings.focusNumberSlider(value, activeUpper)
                update(event)
            }
        }, onDrag = update))
        return y + 34f
    }

    internal fun stepNumberSlider(value: Value<*>, upper: Boolean, direction: Int) {
        val ranged = value as? RangedValue<*> ?: return
        val raw = value.get()
        val rangeLow = numericOf(ranged.range.start)
        val rangeHigh = numericOf(ranged.range.endInclusive)
        val min = minOf(rangeLow, rangeHigh)
        val max = maxOf(rangeLow, rangeHigh)
        if (raw is IntRange || raw is ClosedFloatingPointRange<*>) {
            stepRange(value, raw, upper, direction, min, max)
        } else {
            val current = numericOf(raw)
            val next = (current + direction).coerceIn(min, max)
            if (next != current) {
                applyScalar(value, next, raw is Int)
            }
        }
    }

    private fun stepRange(
        value: Value<*>,
        raw: Any,
        upper: Boolean,
        direction: Int,
        min: Double,
        max: Double,
    ) {
        val integer = raw is IntRange
        var low = numericOf(if (raw is IntRange) raw.first else rangeStart(raw))
        var high = numericOf(if (raw is IntRange) raw.last else rangeEnd(raw))
        if (upper) {
            high = (high + direction).coerceIn(low, max)
        } else {
            low = (low + direction).coerceIn(min, high)
        }
        val text = if (integer) {
            "${low.roundToInt()}..${high.roundToInt()}"
        } else {
            "${formatDecimal(low)}..${formatDecimal(high)}"
        }
        runCatching { value.setByString(text) }
    }

    protected fun formatCurrent(value: Value<*>): String {
        val raw = value.get()
        val suffix = (value as? RangedValue<*>)?.suffix.orEmpty()
        val text = when (raw) {
            is Int -> raw.toString()
            is Float -> formatDecimal(raw.toDouble())
            is Double -> formatDecimal(raw)
            is IntRange -> "${raw.first} - ${raw.last}"
            is ClosedFloatingPointRange<*> ->
                "${formatDecimal(numericOf(raw.start))} - ${formatDecimal(numericOf(raw.endInclusive))}"
            else -> raw.toString()
        }
        return if (suffix.isEmpty()) text else "$text $suffix"
    }

    protected fun formatDecimal(number: Double): String {
        val rounded = (number * 100.0).roundToInt() / 100.0
        return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
    }

    protected fun numericOf(value: Any?): Double = (value as? Number)?.toDouble() ?: 0.0

    private fun rangeStart(raw: Any?): Any? = when (raw) {
        is ClosedFloatingPointRange<*> -> raw.start
        else -> raw
    }

    private fun rangeEnd(raw: Any?): Any? = when (raw) {
        is ClosedFloatingPointRange<*> -> raw.endInclusive
        else -> raw
    }

    protected fun rawText(value: Value<*>): String = when (val raw = value.get()) {
        is Regex -> raw.pattern
        else -> raw.toString()
    }

    private fun applyScalar(value: Value<*>, target: Double, integer: Boolean) {
        val text = if (integer) target.roundToInt().toString() else target.toFloat().toString()
        runCatching { value.setByString(text) }
    }

    private fun applyRange(value: Value<*>, target: Double, upper: Boolean, integer: Boolean) {
        val raw = value.get()
        var low = numericOf(if (raw is IntRange) raw.first else rangeStart(raw))
        var high = numericOf(if (raw is IntRange) raw.last else rangeEnd(raw))
        if (upper) high = max(low, target) else low = min(high, target)
        val text = if (integer) {
            "${low.roundToInt()}..${high.roundToInt()}"
        } else {
            "${formatDecimal(low)}..${formatDecimal(high)}"
        }
        runCatching { value.setByString(text) }
    }

    protected fun beginTextEditor(
        value: Value<*>,
        initial: String,
        onlyDigits: Boolean = false,
        onValue: ((String) -> Unit)? = null,
    ) {
        val allowed: (Char) -> Boolean = if (onlyDigits) Char::isDigit else { _ -> true }
        val submit: (String) -> Unit = onValue ?: { text -> applyText(value, text) }
        screen.beginValueEditor(value, ClickGuiNativeTextEditor(initial, allowed, submit))
    }

    @Suppress("UNCHECKED_CAST")
    private fun applyText(value: Value<*>, text: String) {
        when (val raw = value.get()) {
            is Regex -> runCatching { Regex(text) }.getOrNull()?.let { (value as Value<Regex>).set(it) }
            is String -> (value as Value<String>).set(text)
            else -> runCatching { value.setByString(text) }
        }
    }

    protected fun applyVector(value: Value<*>, text: String) {
        val parts = text.split(',', ' ', ';').filter { it.isNotBlank() }
        runCatching { setVector(value, parts) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun setVector(value: Value<*>, parts: List<String>) {
        when (value.valueType) {
            ValueType.VECTOR3_I -> if (parts.size == 3) {
                (value as Value<Vec3i>).set(Vec3i(parts[0].toInt(), parts[1].toInt(), parts[2].toInt()))
            }
            ValueType.VECTOR3_D -> if (parts.size == 3) {
                (value as Value<Vec3>).set(Vec3(parts[0].toDouble(), parts[1].toDouble(), parts[2].toDouble()))
            }
            ValueType.VECTOR2_F -> if (parts.size == 2) {
                (value as Value<Vector2fc>).set(Vector2f(parts[0].toFloat(), parts[1].toFloat()))
            }
            else -> Unit
        }
    }

    protected fun vectorText(value: Value<*>): String = when (val raw = value.get()) {
        is Vec3i -> "${raw.x}, ${raw.y}, ${raw.z}"
        is Vec3 -> "${formatDecimal(raw.x)}, ${formatDecimal(raw.y)}, ${formatDecimal(raw.z)}"
        is Vector2fc -> "${formatDecimal(raw.x().toDouble())}, ${formatDecimal(raw.y().toDouble())}"
        else -> rawText(value)
    }

    @Suppress("UNCHECKED_CAST")
    protected fun applyColorChannel(value: Value<*>, channel: Int, text: String) {
        val parsed = text.toIntOrNull()?.coerceIn(0, 255) ?: return
        val color = value.get() as? Color4b ?: return
        val next = when (channel) {
            0 -> Color4b(parsed, color.g, color.b, color.a)
            1 -> Color4b(color.r, parsed, color.b, color.a)
            2 -> Color4b(color.r, color.g, parsed, color.a)
            else -> Color4b(color.r, color.g, color.b, parsed)
        }
        (value as? Value<Color4b>)?.set(next)
    }

    protected fun chooseFile(value: Value<*>) {
        val fileValue = value as? FileValue ?: return
        runCatching {
            fileValue.dialogMode.selectFiles(fileValue.supportedExtensions).thenAccept { paths ->
                val selected = paths.firstOrNull() ?: return@thenAccept
                mc.execute { (value as? Value<File>)?.set(File(selected)) }
            }
        }
    }

    protected fun bindingLabel(value: Value<*>): String {
        return when (val raw = value.get()) {
            is InputBind -> if (raw.isUnbound) {
                "None"
            } else {
                val modifiers = raw.modifiers.joinToString(" + ") { it.tag }
                val key = raw.boundKey.displayName.string
                if (modifiers.isEmpty()) key else "$modifiers + $key"
            }
            is InputConstants.Key -> raw.displayName.string
            else -> rawText(value)
        }
    }

    protected fun drawSearchField(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        query: String,
        x: Float,
        y: Float,
        width: Float,
        onActivate: (String) -> Unit,
    ) {
        val bounds = ClickGuiNativeRect(x, y, x + width, y + 18f)
        val editing = screen.editingValue === value
        ClickGuiNativeStyle.rect(graphics, bounds.left, bounds.top, bounds.right, bounds.bottom,
            ClickGuiNativeStyle.panelAlt, 3f,
            if (editing) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.border)
        val text = when {
            editing -> query + "_"
            query.isEmpty() -> "Search"
            else -> query
        }
        ClickGuiNativeStyle.label(graphics, text, x + 5f, y + 4.4f,
            if (query.isEmpty() && !editing) ClickGuiNativeStyle.muted else ClickGuiNativeStyle.text,
            0.84f, max(0f, width - 10f))
        input.add(ClickGuiNativeHotzone(bounds, onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) onActivate(query)
        }))
    }

    protected fun matchesSearch(name: String, query: String): Boolean {
        if (query.isBlank()) {
            return true
        }
        val parts = query.trim().lowercase().split(Regex("\\s+"))
        val lowered = name.lowercase()
        return parts.all { lowered.contains(it) }
    }
}
