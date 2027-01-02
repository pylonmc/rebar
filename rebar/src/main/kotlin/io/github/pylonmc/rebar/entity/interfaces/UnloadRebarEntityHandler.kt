package io.github.pylonmc.rebar.entity.interfaces

import io.github.pylonmc.rebar.entity.EntityListener.logEventHandleErr
import io.github.pylonmc.rebar.event.RebarEntityUnloadEvent
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.jetbrains.annotations.ApiStatus

interface UnloadRebarEntityHandler {
    fun onUnload(event: RebarEntityUnloadEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onUnload(event: RebarEntityUnloadEvent, priority: EventPriority) {
            if (event.rebarEntity is UnloadRebarEntityHandler) {
                try {
                    MultiHandlers.handleEvent(event.rebarEntity, "onUnload", event, priority)
                } catch (e: Exception) {
                    logEventHandleErr(event, e, event.rebarEntity)
                }
            }
        }
    }
}