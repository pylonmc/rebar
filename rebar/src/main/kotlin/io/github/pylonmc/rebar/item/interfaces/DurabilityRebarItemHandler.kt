package io.github.pylonmc.rebar.item.interfaces

import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import io.github.pylonmc.rebar.item.RebarItem
import io.github.pylonmc.rebar.item.RebarItemListener
import io.github.pylonmc.rebar.item.research.Research.Companion.canUse
import org.bukkit.event.EventPriority
import org.bukkit.event.player.PlayerItemBreakEvent
import org.bukkit.event.player.PlayerItemDamageEvent
import org.bukkit.event.player.PlayerItemMendEvent
import org.jetbrains.annotations.ApiStatus

interface DurabilityRebarItemHandler {
    /**
     * Called when the item is damaged (loses durability).
     */
    fun onItemDamaged(event: PlayerItemDamageEvent, priority: EventPriority) {}

    /**
     * Called when the item is broken. (no durability left)
     */
    fun onItemBreak(event: PlayerItemBreakEvent, priority: EventPriority) {}

    /**
     * Called when the item is mended (gains durability).
     */
    fun onItemMended(event: PlayerItemMendEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onItemDamaged(event: PlayerItemDamageEvent, priority: EventPriority) {
            val rebarItem = RebarItem.fromStack(event.item, DurabilityRebarItemHandler::class.java)
            if (rebarItem !is RebarItem) return
            if (!event.player.canUse(rebarItem, false)) {
                return
            }

            try {
                MultiHandlers.handleEvent(rebarItem, "onItemDamaged", event, priority)
            } catch (e: Exception) {
                RebarItemListener.logEventHandleErr(event, e, rebarItem)
            }
        }

        @UniversalHandler(true)
        private fun onItemBreak(event: PlayerItemBreakEvent, priority: EventPriority) {
            val rebarItem = RebarItem.fromStack(event.brokenItem, DurabilityRebarItemHandler::class.java)
            if (rebarItem !is RebarItem) return
            if (!event.player.canUse(rebarItem, false)) {
                return
            }

            try {
                MultiHandlers.handleEvent(rebarItem, "onItemBreak", event, priority)
            } catch (e: Exception) {
                RebarItemListener.logEventHandleErr(event, e, rebarItem)
            }
        }

        @UniversalHandler(true)
        private fun onItemMended(event: PlayerItemMendEvent, priority: EventPriority) {
            val rebarItem = RebarItem.fromStack(event.item, DurabilityRebarItemHandler::class.java)
            if (rebarItem !is RebarItem) return
            if (!event.player.canUse(rebarItem, false)) {
                event.isCancelled = true
                return
            }

            try {
                MultiHandlers.handleEvent(rebarItem, "onItemMended", event, priority)
            } catch (e: Exception) {
                RebarItemListener.logEventHandleErr(event, e, rebarItem)
            }
        }
    }
}