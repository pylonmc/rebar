package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.inventory.FurnaceBurnEvent
import org.bukkit.event.inventory.FurnaceExtractEvent
import org.bukkit.event.inventory.FurnaceSmeltEvent
import org.bukkit.event.inventory.FurnaceStartSmeltEvent
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.inventory.BlockInventoryHolder
import org.jetbrains.annotations.ApiStatus

interface FurnaceRebarBlockHandler {
    fun onFurnaceStart(event: FurnaceStartSmeltEvent, priority: EventPriority) {}
    fun onFurnaceSmelt(event: FurnaceSmeltEvent, priority: EventPriority) {}
    fun onFurnaceExtracted(event: FurnaceExtractEvent, priority: EventPriority) {}
    fun onFurnaceBurnFuel(event: FurnaceBurnEvent, priority: EventPriority) {}
    fun onFurnaceInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {}
    fun onFurnaceItemMoveTo(event: InventoryMoveItemEvent, priority: EventPriority) {}
    fun onFurnaceItemMoveFrom(event: InventoryMoveItemEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler
        private fun onInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {
            val holder = event.inventory.getHolder(false)
            if (holder is BlockInventoryHolder) {
                val rebarBlock = BlockStorage.get(holder.block)
                if (rebarBlock is FurnaceRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(rebarBlock, "onFurnaceInventoryOpen", event, priority)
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
                if (sourceBlock is FurnaceRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(sourceBlock, "onFurnaceItemMoveFrom", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, sourceBlock)
                    }
                }
            }

            val destHolder = event.destination.getHolder(false)
            if (destHolder is BlockInventoryHolder) {
                val destBlock = BlockStorage.get(destHolder.block)
                if (destBlock is FurnaceRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(destBlock, "onFurnaceItemMoveTo", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, destBlock)
                    }
                }
            }
        }

        @UniversalHandler
        private fun onFurnaceStart(event: FurnaceStartSmeltEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is FurnaceRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onFurnaceStart", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler
        private fun onFurnaceSmelt(event: FurnaceSmeltEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is FurnaceRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onFurnaceSmelt", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler
        private fun onFurnaceExtracted(event: FurnaceExtractEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is FurnaceRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onFurnaceExtracted", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler
        private fun onFurnaceBurnFuel(event: FurnaceBurnEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is FurnaceRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onFurnaceBurnFuel", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }
    }
}