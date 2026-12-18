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
package net.ccbluex.liquidbounce.features.module.modules.combat

import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.features.module.modules.combat.killaura.ModuleKillAura
import net.ccbluex.liquidbounce.features.module.modules.movement.ModuleFreeze
import net.ccbluex.liquidbounce.features.module.modules.movement.autododge.ModuleAutoDodge
import net.ccbluex.liquidbounce.features.module.modules.player.ModuleBlink
import net.ccbluex.liquidbounce.features.module.modules.world.scaffold.ModuleScaffold
import net.ccbluex.liquidbounce.utils.aiming.RotationManager
import net.ccbluex.liquidbounce.utils.aiming.RotationsValueGroup
import net.ccbluex.liquidbounce.utils.aiming.data.Rotation
import net.ccbluex.liquidbounce.utils.client.SilentHotbar
import net.ccbluex.liquidbounce.utils.entity.usingItemOrNull
import net.ccbluex.liquidbounce.utils.inventory.Slots
import net.ccbluex.liquidbounce.utils.inventory.findClosestSlot
import net.ccbluex.liquidbounce.utils.kotlin.Priority
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionHand.MAIN_HAND
import net.minecraft.world.InteractionHand.OFF_HAND
import net.minecraft.world.item.ItemUseAnimation
import net.minecraft.world.item.Items

/**
 * AutoShield module
 *
 * Automatically blocks incoming projectiles with a shield
 */
object ModuleAutoShield : ClientModule("AutoShield", ModuleCategories.COMBAT) {
    private val rotations = tree(RotationsValueGroup(this))

    const val RAISE_TICK_NEEDED = 5.0
    const val ROTATION_AHEAD_TICKS = 3.0

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val currentlyBlocking = player.usingItemOrNull?.useAnimation == ItemUseAnimation.BLOCK

        if (isBusy()) {
            SilentHotbar.resetSlot(this)
            mc.options.keyUse.isDown = false
            return@handler
        }

        val inflictedHit = ModuleAutoDodge.getInflictedHit(player.position()) ?: run {
            stopBlocking(player)
            return@handler
        }

        if (!currentlyBlocking && inflictedHit.tickDelta <= RAISE_TICK_NEEDED) {
            return@handler
        }


        if (inflictedHit.tickDelta <= ROTATION_AHEAD_TICKS) {
            val aimPoint = inflictedHit.prevArrowPos.add(inflictedHit.hitPos).scale(0.5)
            val rotation = Rotation.lookingAt(aimPoint, player.eyePosition)
            RotationManager.setRotationTarget(
                rotations.toRotationTarget(rotation, considerInventory = true),
                Priority.IMPORTANT_FOR_USAGE_2,
                this
            )
        }

        val hand = selectBlockingHand(player) ?: run {
            stopBlocking(player)
            return@handler
        }

        if (!currentlyBlocking) {
            mc.options.keyUse.isDown = interaction.useItem(player, hand).consumesAction()
        }
    }
    private fun isBusy() =
    ModuleBlink.running
        || ModuleFreeze.running
        || ModuleScaffold.running
        || (ModuleKillAura.running && ModuleKillAura.targetTracker.target != null)

    private fun selectBlockingHand(player: LocalPlayer): InteractionHand? {
        when {
            MAIN_HAND.isBlockingInHandOf(player) -> return MAIN_HAND
            OFF_HAND.isBlockingInHandOf(player) -> return OFF_HAND
        }

        val slot = Slots.OffhandWithHotbar.findClosestSlot(Items.SHIELD) ?: return null
        SilentHotbar.selectSlotSilently(this, slot, 1)
        return MAIN_HAND
    }

    private fun InteractionHand.isBlockingInHandOf(player: LocalPlayer) =
        player.getItemInHand(this).useAnimation == ItemUseAnimation.BLOCK

    private fun stopBlocking(player: LocalPlayer) {
        if (player.usingItemOrNull?.useAnimation == ItemUseAnimation.BLOCK) {
            interaction.releaseUsingItem(player)
            mc.options.keyUse.isDown = false
        }
    }

}
