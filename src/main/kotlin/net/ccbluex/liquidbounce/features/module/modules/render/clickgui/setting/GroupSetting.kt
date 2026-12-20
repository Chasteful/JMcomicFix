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

import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.group.ValueGroup
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.minecraft.client.gui.GuiGraphicsExtractor

internal abstract class GroupSetting(settings: ClickGuiNativeSettings) : Setting(settings) {
    protected fun drawChildren(
        graphics: GuiGraphicsExtractor,
        group: ValueGroup,
        x: Float,
        y: Float,
        width: Float,
        skip: Value<*>? = null,
    ): Float {
        var cursor = y
        for (entry in group.inner) {
            if (entry === skip || !entry.visibleCondition.asBoolean) continue
            cursor = settings.drawEntry(graphics, entry, x, cursor, width)
        }
        return cursor
    }
}
