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

@file:Suppress("UNCHECKED_CAST")
package net.ccbluex.liquidbounce.utils.render

import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironment
import net.ccbluex.liquidbounce.utils.aiming.RotationManager
import net.ccbluex.liquidbounce.utils.client.mc
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3

data class WireframeEntity(
    private val entity: Entity,
    private var pos: Vec3,
    private val color: Color4b,
    private val outlineColor: Color4b,
) {
    fun render(event: WorldRenderEvent, bodyYaw: Float) {
        val tickDelta = event.partialTicks
        val renderer = mc.entityRenderDispatcher.getRenderer(entity) as EntityRenderer<Entity, EntityRenderState>
        val renderState = renderer.createRenderState(entity, tickDelta)
        renderer.extractRenderState(entity, renderState, tickDelta)

        event.renderEnvironment {
            WireframeRenderer.render(
                this,
                entity,
                renderState,
                bodyYaw,
                pos,
                color,
                outlineColor,
            )
        }
    }
}

fun bodyYaw(entity: Entity, tickDelta: Float): Float {
    val living = entity as? LivingEntity ?: return 0f
    val vanillaBodyYaw = Mth.rotLerp(tickDelta, living.yBodyRotO, living.yBodyRot)
    return if (living == mc.player && RotationManager.running && RotationManager.currentRotation != null) {
        RotationManager.modelYaw(RotationManager.BodyPart.BODY, tickDelta, vanillaBodyYaw)
    } else {
        vanillaBodyYaw
    }
}
