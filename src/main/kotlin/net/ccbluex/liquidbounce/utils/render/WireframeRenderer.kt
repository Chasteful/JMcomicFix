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

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.ccbluex.liquidbounce.injection.mixins.minecraft.render.EnderDragonEntityRendererAccessor
import net.ccbluex.liquidbounce.injection.mixins.minecraft.render.LivingEntityRendererAccessor
import net.ccbluex.liquidbounce.render.WorldRenderEnvironment
import net.ccbluex.liquidbounce.render.drawBox
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.withPositionRelativeToCamera
import net.ccbluex.liquidbounce.render.withPush
import net.ccbluex.liquidbounce.utils.client.mc
import net.ccbluex.liquidbounce.utils.client.network
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.geom.ModelLayers
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.client.model.`object`.equipment.ElytraModel
import net.minecraft.client.model.player.PlayerCapeModel
import net.minecraft.client.renderer.entity.EnderDragonRenderer
import net.minecraft.client.renderer.entity.EntityRenderer
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.renderer.entity.state.AvatarRenderState
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState
import net.minecraft.client.renderer.entity.state.EntityRenderState
import net.minecraft.client.renderer.entity.state.HumanoidRenderState
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState
import net.minecraft.client.renderer.entity.state.SlimeRenderState
import net.minecraft.client.renderer.entity.state.WitherRenderState
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.boss.enderdragon.EnderDragon
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Items
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f

object WireframeRenderer {

    fun render(
        env: WorldRenderEnvironment,
        entity: Entity,
        renderState: EntityRenderState,
        bodyYaw: Float,
        pos: Vec3,
        color: Color4b,
        outlineColor: Color4b,
    ) {
        val renderer = mc.entityRenderDispatcher.getRenderer(entity) as EntityRenderer<Entity, EntityRenderState>
        val model = getModel(renderer) ?: return

        env.renderEntityWireframe(renderer, entity, renderState, bodyYaw, pos, color, outlineColor, model)
    }

    private fun WorldRenderEnvironment.drawPart(part: ModelPart?, color: Color4b, outlineColor: Color4b) {
        part?.visit(poseStack) { _, _, _, cuboid ->
            drawBox(
                AABB(
                    cuboid.minX / 16.0, cuboid.minY / 16.0, cuboid.minZ / 16.0,
                    cuboid.maxX / 16.0, cuboid.maxY / 16.0, cuboid.maxZ / 16.0,
                ),
                color,
                outlineColor,
            )
        }
    }

    private fun WorldRenderEnvironment.drawEquipment(
        player: Player,
        renderState: HumanoidRenderState,
        color: Color4b,
        outlineColor: Color4b,
    ) {
        val entityModelSet = mc.entityModels
        val skin = network.getPlayerInfo(player.uuid)?.skin
        if (skin?.cape != null) {
            val capePart = entityModelSet.bakeLayer(ModelLayers.PLAYER_CAPE)
            PlayerCapeModel(capePart).apply {
                (renderState as? AvatarRenderState)?.let(::setupAnim)
            }
            poseStack.withPush {
                drawPart(capePart, color, outlineColor)
            }
        }

        val elytraStack = player.getItemBySlot(EquipmentSlot.CHEST)
        if (elytraStack.`is`(Items.ELYTRA) && elytraStack.has(DataComponents.EQUIPPABLE)) {
            val elytraPart = entityModelSet.bakeLayer(ModelLayers.ELYTRA)
            ElytraModel(elytraPart).setupAnim(renderState)
            poseStack.withPush {
                drawPart(elytraPart, color, outlineColor)
            }
        }
    }

    private fun getModel(renderer: EntityRenderer<Entity, EntityRenderState>): EntityModel<EntityRenderState>? =
        when (renderer) {
            is EnderDragonRenderer -> (
                renderer as EnderDragonEntityRendererAccessor
            ).model as? EntityModel<EntityRenderState>
            else -> (renderer as? RenderLayerParent<*, *>)?.model as? EntityModel<EntityRenderState>
        }

    @Suppress("CognitiveComplexMethod")
    private fun WorldRenderEnvironment.renderEntityWireframe(
        renderer: EntityRenderer<Entity, EntityRenderState>,
        entity: Entity,
        renderState: EntityRenderState,
        bodyYaw: Float,
        pos: Vec3,
        color: Color4b,
        outlineColor: Color4b,
        model: EntityModel<EntityRenderState>,
    ) {
        withPositionRelativeToCamera(pos) {
            poseStack.withPush {
                if (entity is EnderDragon) {
                    val enderState = renderState as EnderDragonRenderState
                    val f = enderState.getHistoricalPos(7).yRot
                    val g = (enderState.getHistoricalPos(5).y - enderState.getHistoricalPos(10).y).toFloat()
                    poseStack.mulPose(Matrix4f().rotation(Axis.YP.rotationDegrees(-f)))
                    poseStack.mulPose(Matrix4f().rotation(Axis.XP.rotationDegrees(g * 10.0F)))
                    poseStack.translate(0.0F, 0.0F, 1.0F)
                } else if (entity is LivingEntity && renderState is LivingEntityRenderState) {
                    poseStack.scale(renderState.scale, renderState.scale, renderState.scale)
                    (renderer as? LivingEntityRendererAccessor<LivingEntity, LivingEntityRenderState>)
                        ?.invokeSetupRotations(renderState, poseStack, bodyYaw, renderState.scale)
                }

                when (renderState) {
                    is SlimeRenderState -> {
                        val size = renderState.size
                        val squish = renderState.squish
                        val inv = 1.0f / (squish + 1.0f)
                        poseStack.scale(size * inv, size / inv, size * inv)
                    }
                    is WitherRenderState -> {
                        var f = 2.0F
                        if (renderState.invulnerableTicks > 0.0F) {
                            f -= renderState.invulnerableTicks / 220.0F * 0.5F
                        }
                        poseStack.scale(f, f, f)
                    }
                    else -> {
                        val defaultScale = if (entity is Player) 0.9375f else 1.0f
                        poseStack.scale(defaultScale, defaultScale, defaultScale)
                    }
                }

                poseStack.scale(-1f, -1f, 1f)
                poseStack.translate(0.0, -1.501, 0.0)

                model.setupAnim(renderState)
                drawPart(model.root(), color, outlineColor)

                if (entity is Player && renderState is HumanoidRenderState) {
                    drawEquipment(entity, renderState, color, outlineColor)
                }
            }
        }
    }
}
