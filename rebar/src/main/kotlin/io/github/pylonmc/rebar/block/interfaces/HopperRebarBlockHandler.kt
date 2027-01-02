package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.block.Hopper
import org.bukkit.event.EventPriority
import org.bukkit.event.inventory.InventoryPickupItemEvent
import org.jetbrains.annotations.ApiStatus

interface HopperRebarBlockHandler : VanillaInventoryRebarBlockHandler {
    fun onHopperPickUpItem(event: InventoryPickupItemEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onHopperPickUpItem(event: InventoryPickupItemEvent, priority: EventPriority) {
            val holder = event.inventory.getHolder(false)
            if (holder is Hopper) {
                val rebarBlock = BlockStorage.get(holder.block)
                if (rebarBlock is HopperRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(rebarBlock, "onHopperPickUpItem", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, rebarBlock)
                    }
                }
            }
        }
    }
}