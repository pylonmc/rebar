package io.github.pylonmc.rebar.entity.interfaces

import io.github.pylonmc.rebar.entity.EntityListener.logEventHandleErr
import io.github.pylonmc.rebar.entity.EntityStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.entity.EntityUnleashEvent
import org.bukkit.event.entity.PlayerLeashEntityEvent
import org.jetbrains.annotations.ApiStatus

interface LeashRebarEntityHandler {
    fun onLeashed(event: PlayerLeashEntityEvent, priority: EventPriority) {}
    fun onUnleashed(event: EntityUnleashEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onLeashed(event: PlayerLeashEntityEvent, priority: EventPriority) {
            val rebarEntity = EntityStorage.get(event.entity)
            if (rebarEntity is LeashRebarEntityHandler) {
                try {
                    MultiHandlers.handleEvent(rebarEntity, "onLeashed", event, priority)
                } catch (e: Exception) {
                    logEventHandleErr(event, e, rebarEntity)
                }
            }
        }

        @UniversalHandler(true)
        private fun onUnleashed(event: EntityUnleashEvent, priority: EventPriority) {
            val rebarEntity = EntityStorage.get(event.entity)
            if (rebarEntity is LeashRebarEntityHandler) {
                try {
                    MultiHandlers.handleEvent(rebarEntity, "onUnleashed", event, priority)
                } catch (e: Exception) {
                    logEventHandleErr(event, e, rebarEntity)
                }
            }
        }
    }
}