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
import net.minecraft.client.input.MouseButtonEvent

internal data class ClickGuiNativeRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    fun contains(x: Double, y: Double): Boolean =
        x in left..right && y >= top && y <= bottom
}

internal class ClickGuiNativeHotzone(
    val bounds: ClickGuiNativeRect,
    val onPress: (MouseButtonEvent) -> Unit,
    val onDrag: ((MouseButtonEvent) -> Unit)? = null,
    val onRelease: (() -> Unit)? = null,
    val clip: ClickGuiNativeRect? = null,
)

internal class ClickGuiNativeInput {
    private val hotzones = ArrayList<ClickGuiNativeHotzone>()
    private var active: ClickGuiNativeHotzone? = null
    private var clip: ClickGuiNativeRect? = null

    var scale: Float = 1f

    fun reset() {
        hotzones.clear()
    }

    fun add(zone: ClickGuiNativeHotzone) {
        val activeClip = clip
        if (activeClip == null) {
            hotzones.add(zone)
        } else {
            hotzones.add(ClickGuiNativeHotzone(
                zone.bounds, zone.onPress, zone.onDrag, zone.onRelease, activeClip,
            ))
        }
    }

    fun <T> withClip(bounds: ClickGuiNativeRect, block: () -> T): T {
        val previous = clip
        clip = bounds
        return try {
            block()
        } finally {
            clip = previous
        }
    }

    fun press(event: MouseButtonEvent): Boolean {
        val scaled = scaledEvent(event)
        val x = scaled.x()
        val y = scaled.y()
        val hit = hotzones.lastOrNull { it.bounds.contains(x, y) && (it.clip == null || it.clip.contains(x, y)) }
        if (hit == null) {
            active?.onRelease?.invoke()
            active = null
            return false
        }

        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            active = hit
        }
        hit.onPress(scaled)
        return true
    }

    fun drag(event: MouseButtonEvent): Boolean {
        val zone = active ?: return false
        zone.onDrag?.invoke(scaledEvent(event))
        return true
    }

    fun release(): Boolean {
        val zone = active ?: return false
        active = null
        zone.onRelease?.invoke()
        return true
    }

    fun cancel() {
        active?.onRelease?.invoke()
        active = null
    }

    private fun scaledEvent(event: MouseButtonEvent): MouseButtonEvent {
        if (scale == 1f) {
            return event
        }
        return MouseButtonEvent(event.x() / scale, event.y() / scale, event.buttonInfo())
    }
}

internal class ClickGuiNativeTextEditor(
    val original: String,
    val allowed: (Char) -> Boolean = { true },
    val onSubmit: (String) -> Unit,
    val onChange: (String) -> Unit = {},
) {
    var value = original
        private set

    fun type(codepoint: Int) {
        if (value.length >= 512) {
            return
        }

        val typed = String(Character.toChars(codepoint))
        if (typed.all(allowed)) {
            value += typed
            onChange(value)
        }
    }

    fun backspace() {
        if (value.isNotEmpty()) {
            value = value.dropLast(1)
            onChange(value)
        }
    }

    fun clear() {
        if (value.isEmpty()) {
            return
        }
        value = ""
        onChange(value)
    }
}
