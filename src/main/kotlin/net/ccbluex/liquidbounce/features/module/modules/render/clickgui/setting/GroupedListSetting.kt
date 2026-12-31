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
import net.ccbluex.liquidbounce.config.types.Value
import net.ccbluex.liquidbounce.config.types.list.GroupOrElement
import net.ccbluex.liquidbounce.config.types.list.GroupedRegistryListValue
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeHotzone
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeRect
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeSettings
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeStyle
import net.ccbluex.liquidbounce.features.module.modules.render.clickgui.ClickGuiNativeTextEditor
import net.ccbluex.liquidbounce.utils.client.mc
import net.ccbluex.liquidbounce.utils.combat.targetCategories
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ai.attributes.DefaultAttributes
import kotlin.math.max
import kotlin.math.min

@Suppress("detekt:TooManyFunctions")
internal class GroupedListSetting(settings: ClickGuiNativeSettings) :
    Setting(settings) {
    private val searches = mutableMapOf<Value<*>, String>()
    private val expandedGroups = mutableMapOf<Value<*>, MutableSet<String>>()
    private var cachedLevel: ClientLevel? = null
    private var hasCategories = false
    private var categories: Map<String, List<EntityType<*>>> = emptyMap()
    private var ungrouped: List<EntityType<*>> = emptyList()

    override fun draw(
        graphics: GuiGraphicsExtractor,
        value: Value<*>,
        x: Float,
        y: Float,
        width: Float,
    ): Float {
        val grouped = value as? GroupedRegistryListValue<*, *, *> ?: return y
        val isExpanded = settings.isExpanded(value)
        val query = searches[value].orEmpty()
        header(graphics, value, x, y, width, arrowExpanded = isExpanded)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(x, y, x + width, y + 18f), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && !settings.toggleExpanded(value)) {
                searches.remove(value)
                expandedGroups.remove(value)
            }
        }))
        if (!isExpanded) {
            return y + 20f
        }
        refreshTypes()
        var cursor = y + 21f
        drawSearchField(graphics, value, query, x, cursor, width) { beginSearch(value, query) }
        cursor += 22f
        val selected = SettingIcons.collectionOf(value)
        val context = GroupRowContext(graphics, value, grouped, selected, x, width)
        val groups = visibleGroups(grouped.groups, query)
        for (group in groups) {
            cursor = drawGroup(context, group, cursor)
        }
        val matchingItems = ungrouped.filter { matchesSearch(SettingIcons.name(it), query) }
        for (type in matchingItems) {
            drawMemberRow(context, null, type, cursor)
            cursor += 22f
        }
        if (groups.isEmpty() && matchingItems.isEmpty()) {
            ClickGuiNativeStyle.label(graphics, "No matching items", x + 5f, cursor + 3f,
                ClickGuiNativeStyle.muted, 0.82f, max(0f, width - 10f))
            return cursor + 18f
        }
        return cursor + 4f
    }

    private fun refreshTypes() {
        val level = mc.level
        if (hasCategories && cachedLevel === level) {
            return
        }
        cachedLevel = level
        hasCategories = true
        if (level == null) {
            categories = emptyMap()
            ungrouped = emptyList()
            return
        }
        val entries = level.targetCategories()
        categories = entries.groupBy({ it.second.key }, { it.first })
            .mapValues { (_, types) -> types.sortedBy { SettingIcons.name(it) } }
        val categorizedTypes = entries.mapTo(mutableSetOf()) { it.first }
        ungrouped = BuiltInRegistries.ENTITY_TYPE
            .filter { DefaultAttributes.hasSupplier(it) && it !in categorizedTypes }
            .sortedBy { SettingIcons.name(it) }
    }

    private fun visibleGroups(
        groups: Collection<GroupedRegistryListValue.Choice>,
        query: String,
    ): List<GroupView> = groups.mapNotNull { choice ->
        val members = categories[choice.value].orEmpty()
        val nameMatches = matchesSearch(choice.name, query)
        val matchingMembers = if (nameMatches) {
            members
        } else {
            members.filter { matchesSearch(SettingIcons.name(it), query) }
        }
        if (!nameMatches && matchingMembers.isEmpty()) {
            return@mapNotNull null
        }
        GroupView(choice, members, matchingMembers)
    }

    private fun beginSearch(value: Value<*>, query: String) {
        screen.beginValueEditor(value, ClickGuiNativeTextEditor(
            original = query,
            onSubmit = { searches[value] = it },
            onChange = { searches[value] = it },
        ))
    }

    private fun drawGroup(context: GroupRowContext, group: GroupView, y: Float): Float {
        val expanded = context.isGroupExpanded(group.entry.value)
        drawGroupRow(context, group, y, expanded)
        var cursor = y + 22f
        if (expanded) {
            for (type in group.shown) {
                drawMemberRow(context, group, type, cursor)
                cursor += 22f
            }
        }
        return cursor
    }

    @Suppress("detekt:CognitiveComplexMethod")
    private fun drawGroupRow(context: GroupRowContext, group: GroupView, y: Float, expanded: Boolean) {
        val graphics = context.graphics
        val right = context.x + context.width
        ClickGuiNativeStyle.rect(graphics, context.x, y, right, y + 20f, ClickGuiNativeStyle.panelAlt, 3f)
        SettingIcons.draw(graphics, group.entry.icon, context.x + 4f, y + 2f, 16f)
        val tickedCount = tickedCount(context.selected, group)
        val complete = group.members.isNotEmpty() && tickedCount == group.members.size
        val count = "$tickedCount/${group.members.size}"
        val countWidth = min(ClickGuiNativeStyle.width(count, 0.78f), 52f)
        ClickGuiNativeStyle.label(graphics, group.entry.name, context.x + 24f, y + 5f,
            if (tickedCount == 0) ClickGuiNativeStyle.dimmed else ClickGuiNativeStyle.text,
            0.86f, max(0f, context.width - countWidth - 70f))
        ClickGuiNativeStyle.rightLabel(graphics, count, right - 40f, y + 5.5f,
            if (complete) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.muted, 0.78f, 52f)
        ClickGuiNativeStyle.centeredLabel(graphics, if (expanded) "v" else ">", right - 30f, y + 5f,
            ClickGuiNativeStyle.muted, 0.82f, 14f)
        ClickGuiNativeStyle.centeredLabel(graphics, if (tickedCount > 0) "v" else "-", right - 9f, y + 5f,
            if (tickedCount > 0) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.muted, 0.86f, 16f)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(context.x, y, right - 22f, y + 20f), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) toggleGroup(group.entry.value, context.value)
        }))
        if (group.members.isNotEmpty()) {
            input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(right - 22f, y, right, y + 20f),
                onPress = { event ->
                    if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                        toggleMembers(context, group, group.members.toSet(), !complete)
                    }
                }))
        }
    }

    private fun drawMemberRow(
        context: GroupRowContext,
        group: GroupView?,
        type: EntityType<*>,
        y: Float,
    ) {
        val graphics = context.graphics
        val right = context.x + context.width
        val active = isMemberSelected(context.selected, group?.entry?.value, type)
        ClickGuiNativeStyle.rect(graphics, context.x, y, right, y + 20f, ClickGuiNativeStyle.panelAlt, 3f)
        SettingIcons.draw(graphics, type, context.x + 8f, y + 2f, 16f)
        ClickGuiNativeStyle.label(graphics, SettingIcons.name(type), context.x + 28f, y + 5f,
            if (active) ClickGuiNativeStyle.text else ClickGuiNativeStyle.dimmed, 0.84f,
            max(0f, context.width - 50f))
        ClickGuiNativeStyle.centeredLabel(graphics, if (active) "v" else "-", right - 9f, y + 5f,
            if (active) ClickGuiNativeStyle.accent else ClickGuiNativeStyle.muted, 0.86f, 16f)
        input.add(ClickGuiNativeHotzone(ClickGuiNativeRect(context.x, y, right, y + 20f), onPress = { event ->
            if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                toggleMembers(context, group, setOf(type), !active)
            }
        }))
    }

    private fun isMemberSelected(selected: Collection<*>, groupKey: String?, type: EntityType<*>): Boolean =
        isElementSelected(selected, type) || groupKey != null && isGroupSelected(selected, groupKey)

    private fun tickedCount(selected: Collection<*>, group: GroupView): Int {
        if (isGroupSelected(selected, group.entry.value)) {
            return group.members.size
        }
        return group.members.count { isElementSelected(selected, it) }
    }

    private fun toggleGroup(key: String, value: Value<*>) {
        val groups = expandedGroups.getOrPut(value) { mutableSetOf() }
        if (!groups.add(key)) {
            groups.remove(key)
        }
    }


    private fun toggleMembers(
        context: GroupRowContext,
        group: GroupView?,
        targets: Set<EntityType<*>>,
        enabled: Boolean,
    ) {
        if (targets.isEmpty()) {
            return
        }
        val entry = group?.entry
        if (entry == null) {
            val copy = SettingIcons.copyOf(context.selected)
            copy.removeAll { it is GroupOrElement.Element<*> && it.element in targets }
            if (enabled) {
                targets.forEach { copy.add(GroupOrElement.Element(it)) }
            }
            SettingIcons.applyCollection(context.value, copy)
            return
        }
        val members = entry.let { categories[it.value].orEmpty() }
        val ticked = members.filter { isMemberSelected(context.selected, entry.value, it) }.toSet()
        val next = if (enabled) ticked + targets else ticked - targets
        val copy = SettingIcons.copyOf(context.selected)
        copy.removeAll { wrapper ->
            isGroupOf(wrapper, entry.value) || wrapper is GroupOrElement.Element<*> && wrapper.element in members
        }

        if (members.isNotEmpty() && next.size == members.size) {
            copy.add(GroupOrElement.Group(entry.group))
        } else {
            members.filter { it in next }.forEach { copy.add(GroupOrElement.Element(it)) }
        }
        SettingIcons.applyCollection(context.value, copy)
    }

    private fun isGroupOf(wrapper: Any?, key: String?): Boolean =
        key != null && wrapper is GroupOrElement.Group<*> && wrapper.group.key == key

    private fun isGroupSelected(selected: Collection<*>, key: String): Boolean =
        selected.any { isGroupOf(it, key) }

    private fun isElementSelected(selected: Collection<*>, type: EntityType<*>): Boolean =
        selected.any { it is GroupOrElement.Element<*> && it.element == type }

    private fun GroupRowContext.isGroupExpanded(key: String): Boolean =
        expandedGroups[value]?.contains(key) == true

    private data class GroupView(
        val entry: GroupedRegistryListValue.Choice,
        val members: List<EntityType<*>>,
        val shown: List<EntityType<*>>,
    )

    private data class GroupRowContext(
        val graphics: GuiGraphicsExtractor,
        val value: Value<*>,
        val grouped: GroupedRegistryListValue<*, *, *>,
        val selected: Collection<*>,
        val x: Float,
        val width: Float,
    )
}
