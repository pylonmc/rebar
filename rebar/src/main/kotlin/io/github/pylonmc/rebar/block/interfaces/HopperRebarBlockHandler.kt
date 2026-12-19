package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.block.Hopper
import org.bukkit.event.EventPriority
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.event.inventory.InventoryPickupItemEvent
import org.bukkit.inventory.BlockInventoryHolder
import org.jetbrains.annotations.ApiStatus

interface HopperRebarBlockHandler {
    fun onHopperInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {}
    fun onHopperItemMoveTo(event: InventoryMoveItemEvent, priority: EventPriority) {}
    fun onHopperItemMoveFrom(event: InventoryMoveItemEvent, priority: EventPriority) {}
    fun onHopperPickUpItem(event: InventoryPickupItemEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler
        private fun onInventoryPickup(event: InventoryPickupItemEvent, priority: EventPriority) {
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

        @UniversalHandler
        private fun onInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {
            val holder = event.inventory.getHolder(false)
            if (holder is BlockInventoryHolder) {
                val rebarBlock = BlockStorage.get(holder.block)
                if (rebarBlock is VanillaInventoryRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(rebarBlock, "onHopperInventoryOpen", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, rebarBlock)
                    }
                }
            }
        }

        @UniversalHandler
        private fun onItemMove(event: InventoryMoveItemEvent, priority: EventPriority) {
            val sourceHolder = event.source.getHolder(false)
            if (sourceHolder is BlockInventoryHolder) {
                val sourceBlock = BlockStorage.get(sourceHolder.block)
                if (sourceBlock is VanillaInventoryRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(sourceBlock, "onHopperItemMoveFrom", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, sourceBlock)
                    }
                }
            }

            val destHolder = event.destination.getHolder(false)
            if (destHolder is BlockInventoryHolder) {
                val destBlock = BlockStorage.get(destHolder.block)
                if (destBlock is VanillaInventoryRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(destBlock, "onHopperItemMoveTo", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, destBlock)
                    }
                }
            }
        }
    }
}