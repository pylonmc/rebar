package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.block.BellResonateEvent
import org.bukkit.event.block.BellRingEvent
import org.jetbrains.annotations.ApiStatus

interface BellRebarBlockHandler {
    fun onBellRing(event: BellRingEvent, priority: EventPriority) {}
    fun onBellResonate(event: BellResonateEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onBellRing(event: BellRingEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is BellRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onBellRing", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler(true)
        private fun onBellResonate(event: BellResonateEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is BellRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onBellResonate", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }
    }
}