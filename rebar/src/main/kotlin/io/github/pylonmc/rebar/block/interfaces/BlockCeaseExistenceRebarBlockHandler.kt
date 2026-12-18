package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.event.RebarBlockCeaseExistenceEvent
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.jetbrains.annotations.ApiStatus

interface BlockCeaseExistenceRebarBlockHandler {
    fun onCeaseExistence(event: RebarBlockCeaseExistenceEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler
        private fun onCeaseExisting(event: RebarBlockCeaseExistenceEvent, priority: EventPriority) {
            if (event.rebarBlock is BlockCeaseExistenceRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(event.rebarBlock, "onCeaseExistence", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, event.rebarBlock)
                }
            }
        }
    }
}