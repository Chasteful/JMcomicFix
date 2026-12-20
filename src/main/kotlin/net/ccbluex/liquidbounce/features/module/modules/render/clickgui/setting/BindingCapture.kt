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
import net.ccbluex.liquidbounce.config.types.BindValue
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.ValueType
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.utils.input.InputBind
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent

internal class BindingCapture(private val settings: ClickGuiNativeSettings) {
    private var captureTarget: Value<*>? = null
    private val captureModifiers = mutableSetOf<InputBind.Modifier>()
    private var captureModifierKey: InputConstants.Key? = null
    private var captureDeadlineNanos = 0L

    val isCapturing: Boolean
        get() = captureTarget != null

    fun reset() {
        clearCapture()
    }

    fun begin(value: Value<*>) {
        settings.input.cancel()
        clearCapture()
        captureTarget = value
    }

    fun isCapturingFor(value: Value<*>): Boolean = captureTarget === value

    fun captureKey(event: KeyEvent): Boolean {
        finishExpiredCapture()
        val target = captureTarget ?: return false
        if (event.isEscape) {
            clearCapture()
            unbind(target)
            return true
        }
        val key = InputConstants.getKey(event)
        val modifier = if (key.type == InputConstants.Type.KEYBOARD) InputBind.Modifier.of(key.value) else null
        if (modifier != null) {
            captureModifiers.add(modifier)
            captureModifierKey = key
            captureDeadlineNanos = System.nanoTime() + 1_000_000_000L
            return true
        }
        val modifiers = captureModifiers.toMutableSet()
        modifiers.addAll(InputBind.Modifier.fromRawValue(event.modifiers()))
        clearCapture()
        setCaptured(target, key, modifiers)
        return true
    }

    fun captureMouse(event: MouseButtonEvent): Boolean {
        finishExpiredCapture()
        val target = captureTarget ?: return false
        val modifiers = captureModifiers.toMutableSet()
        modifiers.addAll(InputBind.Modifier.fromRawValue(event.modifiers()))
        val key = InputConstants.Type.MOUSE.getOrCreate(event.button())
        clearCapture()
        setCaptured(target, key, modifiers)
        return true
    }

    fun finishExpiredCapture() {
        if (captureTarget == null || captureDeadlineNanos == 0L || System.nanoTime() < captureDeadlineNanos) {
            return
        }
        val target = captureTarget ?: return
        val key = captureModifierKey
        if (key == null) {
            clearCapture()
            return
        }
        val modifiers = captureModifiers.toMutableSet()
        if (key.type == InputConstants.Type.KEYBOARD) {
            InputBind.Modifier.of(key.value)?.let(modifiers::remove)
        }
        clearCapture()
        setCaptured(target, key, modifiers)
    }

    @Suppress("UNCHECKED_CAST")
    fun unbind(value: Value<*>) {
        when (value) {
            is BindValue -> value.set(value.get().copy(boundKey = InputConstants.UNKNOWN, modifiers = emptySet()))
            else -> {
                if (value.valueType == ValueType.KEY) {
                    (value as Value<InputConstants.Key>).set(InputConstants.UNKNOWN)
                }
            }
        }
    }

    private fun clearCapture() {
        captureTarget = null
        captureModifiers.clear()
        captureModifierKey = null
        captureDeadlineNanos = 0L
    }

    @Suppress("UNCHECKED_CAST")
    private fun setCaptured(target: Value<*>, key: InputConstants.Key, modifiers: Set<InputBind.Modifier>) {
        if (target is BindValue) {
            target.set(target.get().copy(boundKey = key, modifiers = modifiers))
        } else {
            if (target.valueType == ValueType.KEY) {
                (target as Value<InputConstants.Key>).set(key)
            }
        }
    }
}
