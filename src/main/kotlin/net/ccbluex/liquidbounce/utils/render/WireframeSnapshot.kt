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

package net.ccbluex.liquidbounce.utils.render

import net.ccbluex.liquidbounce.render.WorldRenderEnvironment
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3

data class WireframeSnapshot(
    val pos: Vec3,
    val creationTime: Long,
    val bodyYaw: Float,
    val yaw: Float,
    val pitch: Float,
    val entity: LivingEntity,
    val cachedRenderState: EntityRenderState,
) {
    fun render(
        env: WorldRenderEnvironment,
        color: Color4b,
        outlineColor: Color4b,
    ) = WireframeRenderer.render(env, entity, cachedRenderState, bodyYaw, pos, color, outlineColor)
}
