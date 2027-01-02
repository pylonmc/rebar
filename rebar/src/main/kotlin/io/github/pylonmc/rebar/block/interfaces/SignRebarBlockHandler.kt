package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import io.papermc.paper.event.player.PlayerOpenSignEvent
import org.bukkit.event.EventPriority
import org.bukkit.event.block.SignChangeEvent
import org.jetbrains.annotations.ApiStatus

interface SignRebarBlockHandler {
    fun onSignChange(event: SignChangeEvent, priority: EventPriority) {}
    fun onSignOpen(event: PlayerOpenSignEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onSignChange(event: SignChangeEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.block)
            if (rebarBlock is SignRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onSignChange", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }

        @UniversalHandler(true)
        private fun onSignOpen(event: PlayerOpenSignEvent, priority: EventPriority) {
            val rebarBlock = BlockStorage.get(event.sign.block)
            if (rebarBlock is SignRebarBlockHandler) {
                try {
                    MultiHandlers.handleEvent(rebarBlock, "onSignOpen", event, priority)
                } catch (e: Exception) {
                    BlockListener.logEventHandleErr(event, e, rebarBlock)
                }
            }
        }
    }
}