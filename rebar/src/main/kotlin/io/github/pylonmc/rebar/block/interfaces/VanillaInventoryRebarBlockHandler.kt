package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.inventory.BlockInventoryHolder
import org.jetbrains.annotations.ApiStatus

/**
 * Represents blocks which can naturally store items such as chests and hoppers.
 */
interface VanillaInventoryRebarBlockHandler {
    fun onInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {}
    fun onItemMoveTo(event: InventoryMoveItemEvent, priority: EventPriority) {}
    fun onItemMoveFrom(event: InventoryMoveItemEvent, priority: EventPriority) {}

    /**
     * Note: We split InventoryMoveItemEvent into 2 separate handlers so that we can set UniveralHandler#checkHandler to true.
     *      *  which will filter out calls when we don't have a handler with the corresponding type/priority, but
     *      *  it only works on one method at a time, so we can't use it for both onItemMoveTo and onItemMoveFrom in the same method.
     */
    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {
            val holder = event.inventory.getHolder(false)
            if (holder is BlockInventoryHolder) {
                val rebarBlock = BlockStorage.get(holder.block)
                if (rebarBlock is VanillaInventoryRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(rebarBlock, "onInventoryOpen", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, rebarBlock)
                    }
                }
            }
        }

        @UniversalHandler(true)
        private fun onItemMoveFrom(event: InventoryMoveItemEvent, priority: EventPriority) {
            val sourceHolder = event.source.getHolder(false)
            if (sourceHolder is BlockInventoryHolder) {
                val sourceBlock = BlockStorage.get(sourceHolder.block)
                if (sourceBlock is VanillaInventoryRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(sourceBlock, "onItemMoveFrom", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, sourceBlock)
                    }
                }
            }
        }

        @UniversalHandler(true)
        private fun onItemMoveTo(event: InventoryMoveItemEvent, priority: EventPriority) {
            val destHolder = event.destination.getHolder(false)
            if (destHolder is BlockInventoryHolder) {
                val destBlock = BlockStorage.get(destHolder.block)
                if (destBlock is VanillaInventoryRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(destBlock, "onItemMoveTo", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, destBlock)
                    }
                }
            }
        }
    }
}