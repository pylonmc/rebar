package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.player.PlayerToggleSneakEvent
import org.jetbrains.annotations.ApiStatus

interface SneakRebarBlockHandler {

    /**
     * Called whenever any player starts sneaking while standing on this block.
     */
    fun onSneakStart(event: PlayerToggleSneakEvent, priority: EventPriority) {}

    /**
     * Called whenever any player stops sneaking while standing on this block.
     */
    fun onSneakStop(event: PlayerToggleSneakEvent, priority: EventPriority) {}

    /**
     * TODO: Rework the logic for determining the block underneath the player, out of scope for this PR but a worthy improvement
     * Note: We split this into 2 separate handlers so that we can set UniveralHandler#checkHandler to true.
     *  which will filter out calls when we don't have a handler with the corresponding type/priority, but
     *  it only works on one method at a time, so we can't use it for both onSneakStart and onSneakStop in the same method.
     */
    @ApiStatus.Internal
    companion object : MultiListener {

        @UniversalHandler(true)
        private fun onSneakStart(event: PlayerToggleSneakEvent, priority: EventPriority) {
            if (!event.isSneaking) return

            val blockIn = event.player.location.block
            val blockUnder = blockIn.getRelative(0, -1, 0)
            val rebarBlock = BlockStorage.get(blockUnder) ?: BlockStorage.get(blockIn)
            if (rebarBlock is SneakRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onSneakStart", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler(true)
        private fun onSneakStop(event: PlayerToggleSneakEvent, priority: EventPriority) {
            if (event.isSneaking) return

            val blockIn = event.player.location.block
            val blockUnder = blockIn.getRelative(0, -1, 0)
            val rebarBlock = BlockStorage.get(blockUnder) ?: BlockStorage.get(blockIn)
            if (rebarBlock is SneakRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onSneakStop", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }
    }
}