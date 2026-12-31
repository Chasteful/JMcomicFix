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

import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.ValueType
import net.ccbluex.liquidbounce.config.types.group.ModeValueGroup
import net.ccbluex.liquidbounce.config.types.group.ToggleableValueGroup
import net.ccbluex.liquidbounce.config.types.group.ValueGroup
import net.ccbluex.liquidbounce.config.types.list.GroupedRegistryListValue
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.BindSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.BindingCapture
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.BooleanSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.ChoiceSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.ColorSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.ConfigurableSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.CurveSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.FileSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.FloatRangeSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.FloatSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.GroupedListSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.IntRangeSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.IntSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.KeySetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.ModeSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.MultiChoiceSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.MutableListSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.NamedItemListSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.RegistryListSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.Setting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.SummarySetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.TextSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.ToggleableSetting
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.setting.VectorSetting
import net.ccbluex.liquidbounce.integration.interop.persistant.PersistentLocalStorage
import net.minecraft.client.gui.GuiGraphicsExtractor

@Suppress("detekt:TooManyFunctions")
internal class ClickGuiNativeSettings(
    internal val screen: ClickGuiNativeScreen,
    internal val input: ClickGuiNativeInput,
) {
    internal val bindingCapture = BindingCapture(this)
    private val modeRenderer = ModeSetting(this)
    private val toggleableRenderer = ToggleableSetting(this)
    private val configurableRenderer = ConfigurableSetting(this)
    private val multiChoiceRenderer = MultiChoiceSetting(this)
    private val groupedListRenderer = GroupedListSetting(this)
    private val renderers: Map<ValueType, Setting> = mapOf(
        ValueType.BOOLEAN to BooleanSetting(this),
        ValueType.INT to IntSetting(this),
        ValueType.FLOAT to FloatSetting(this),
        ValueType.INT_RANGE to IntRangeSetting(this),
        ValueType.FLOAT_RANGE to FloatRangeSetting(this),
        ValueType.TEXT to TextSetting(this),
        ValueType.COLOR to ColorSetting(this),
        ValueType.CHOOSE to ChoiceSetting(this),
        ValueType.MULTI_CHOOSE to multiChoiceRenderer,
        ValueType.KEY to KeySetting(this),
        ValueType.BIND to BindSetting(this),
        ValueType.FILE to FileSetting(this),
        ValueType.VECTOR3_I to VectorSetting(this),
        ValueType.VECTOR3_D to VectorSetting(this),
        ValueType.VECTOR2_F to VectorSetting(this),
        ValueType.CURVE to CurveSetting(this),
        ValueType.LIST to MutableListSetting(this),
        ValueType.MUTABLE_LIST to MutableListSetting(this),
        ValueType.NAMED_ITEM_LIST to NamedItemListSetting(this),
        ValueType.REGISTRY_LIST to RegistryListSetting(this),
        ValueType.REGISTRY_MUTABLE_LIST to RegistryListSetting(this),
    )
    private val summaryRenderer = SummarySetting(this)
    private val transientExpanded = mutableSetOf<Any>()
    private var focusedSlider: Value<*>? = null
    private var focusedSliderUpper = false
    internal var curveDragIndex: Int? = null

    fun reset() {
        bindingCapture.reset()
        curveDragIndex = null
        focusedSlider = null
    }

    internal fun focusNumberSlider(value: Value<*>, upper: Boolean) {
        focusedSlider = value
        focusedSliderUpper = upper
    }

    internal fun clearNumberSliderFocus() {
        focusedSlider = null
    }

    internal fun stepFocusedNumberSlider(direction: Int): Boolean {
        val value = focusedSlider ?: return false
        val renderer = renderers[value.valueType] ?: return false
        renderer.stepNumberSlider(value, focusedSliderUpper, direction)
        return true
    }

    fun draw(
        graphics: GuiGraphicsExtractor,
        module: ClientModule,
        x: Float,
        y: Float,
        width: Float,
    ): Float = drawContents(graphics, module, x, y + 6f, width, module.enabledValue) + 6f

    fun drawGroup(
        graphics: GuiGraphicsExtractor,
        group: ValueGroup,
        x: Float,
        y: Float,
        width: Float,
    ): Float = drawContents(graphics, group, x, y + 6f, width, null) + 6f

    private fun drawContents(
        graphics: GuiGraphicsExtractor,
        group: ValueGroup,
        x: Float,
        startY: Float,
        width: Float,
        skip: Value<*>?,
    ): Float {
        bindingCapture.finishExpiredCapture()
        var cursor = startY
        for (entry in group.inner) {
            if (entry === skip || !entry.visibleCondition.asBoolean) {
                continue
            }
            cursor = drawEntry(graphics, entry, x, cursor, width)
        }
        return cursor
    }

    internal fun drawEntry(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float = when {
        value is ModeValueGroup<*> -> modeRenderer.draw(graphics, value, x, y, width)
        value is ToggleableValueGroup -> toggleableRenderer.draw(graphics, value, x, y, width)
        value is ValueGroup -> configurableRenderer.draw(graphics, value, x, y, width)
        value is GroupedRegistryListValue<*, *, *> -> groupedListRenderer.draw(graphics, value, x, y, width)
        else -> (renderers[value.valueType] ?: summaryRenderer).draw(graphics, value, x, y, width)
    }

    private fun expansionPreference(value: Any): String? =
        (value as? Value<*>)?.key?.let { "clickgui.expanded.$it" }

    internal fun isExpanded(value: Any): Boolean {
        val preference = expansionPreference(value)
        return if (preference != null) {
            PersistentLocalStorage.map[preference]?.toBooleanStrictOrNull() ?: false
        } else {
            value in transientExpanded
        }
    }

    internal fun setExpanded(value: Any, expanded: Boolean): Boolean {
        val preference = expansionPreference(value)
        if (preference != null) {
            PersistentLocalStorage.map[preference] = expanded.toString()
            PersistentLocalStorage.saveToDisk()
        } else if (expanded) {
            transientExpanded.add(value)
        } else {
            transientExpanded.remove(value)
        }
        return expanded
    }

    internal fun toggleExpanded(value: Any): Boolean = setExpanded(value, !isExpanded(value))

}
