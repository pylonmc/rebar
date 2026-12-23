package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.event.RebarBlockRemoveEvent
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.jetbrains.annotations.ApiStatus

interface BlockRemoveRebarBlockHandler {
    fun onBlockRemove(event: RebarBlockRemoveEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler
        private fun onCeaseExisting(event: RebarBlockRemoveEvent, priority: EventPriority) {
            if (event.rebarBlock is BlockRemoveRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(event.rebarBlock, "onBlockRemove", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, event.rebarBlock)
                }
            }
        }
    }
}