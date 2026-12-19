package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import io.papermc.paper.event.player.PlayerInsertLecternBookEvent
import io.papermc.paper.event.player.PlayerLecternPageChangeEvent
import org.bukkit.event.EventPriority
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.InventoryOpenEvent
import org.bukkit.event.player.PlayerTakeLecternBookEvent
import org.bukkit.inventory.BlockInventoryHolder
import org.jetbrains.annotations.ApiStatus

interface LecternRebarBlockHandler {
    fun onLecternBookInsert(event: PlayerInsertLecternBookEvent, priority: EventPriority) {}
    fun onLecternBookRemove(event: PlayerTakeLecternBookEvent, priority: EventPriority) {}
    fun onLecternPageChange(event: PlayerLecternPageChangeEvent, priority: EventPriority) {}

    fun onLecternInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {}
    /**
     * Note: vanilla hoppers & hopper minecarts do not currently interact with lecterns
     */
    fun onLecternItemMoveTo(event: InventoryMoveItemEvent, priority: EventPriority) {}

    /**
     * Note: vanilla hoppers & hopper minecarts do not currently interact with lecterns
     */
    fun onLecternItemMoveFrom(event: InventoryMoveItemEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler
        private fun onInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) {
            val holder = event.inventory.getHolder(false)
            if (holder is BlockInventoryHolder) {
                val rebarBlock = BlockStorage.get(holder.block)
                if (rebarBlock is LecternRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(rebarBlock, "onLecternInventoryOpen", event, priority)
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
                if (sourceBlock is LecternRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(sourceBlock, "onLecternItemMoveFrom", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, sourceBlock)
                    }
                }
            }

            val destHolder = event.destination.getHolder(false)
            if (destHolder is BlockInventoryHolder) {
                val destBlock = BlockStorage.get(destHolder.block)
                if (destBlock is LecternRebarBlockHandler) {
                    try {
                        MultiHandlers.handleEvent(destBlock, "onLecternItemMoveTo", event, priority)
                    } catch (e: Exception) {
                        BlockListener.logEventHandleErr(event, e, destBlock)
                    }
                }
            }
        }

        @UniversalHandler
        private fun onLecternBookInsert(event: PlayerInsertLecternBookEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is LecternRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onLecternBookInsert", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler
        private fun onLecternBookRemove(event: PlayerTakeLecternBookEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.lectern?.block)
            if (rebarBlock is LecternRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onLecternBookRemove", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler
        private fun onLecternPageChange(event: PlayerLecternPageChangeEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.lectern?.block)
            if (rebarBlock is LecternRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onLecternPageChange", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }
    }
}