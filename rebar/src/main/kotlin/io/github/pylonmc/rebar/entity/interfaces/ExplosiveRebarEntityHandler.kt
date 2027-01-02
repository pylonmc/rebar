package io.github.pylonmc.rebar.entity.interfaces

import io.github.pylonmc.rebar.entity.EntityListener.logEventHandleErr
import io.github.pylonmc.rebar.entity.EntityStorage
import io.github.pylonmc.rebar.event.api.MultiListener
import io.github.pylonmc.rebar.event.api.annotation.MultiHandlers
import io.github.pylonmc.rebar.event.api.annotation.UniversalHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.entity.ExplosionPrimeEvent
import org.jetbrains.annotations.ApiStatus

interface ExplosiveRebarEntityHandler {
    fun onExplosionPrime(event: ExplosionPrimeEvent, priority: EventPriority) {}
    fun onExplode(event: EntityExplodeEvent, priority: EventPriority) {}

    @ApiStatus.Internal
    companion object : MultiListener {
        @UniversalHandler(true)
        private fun onExplosionPrime(event: ExplosionPrimeEvent, priority: EventPriority) {
            val rebarEntity = EntityStorage.get(event.entity)
            if (rebarEntity is ExplosiveRebarEntityHandler) {
                try {
                    MultiHandlers.handleEvent(rebarEntity, "onExplosionPrime", event, priority)
                } catch (e: Exception) {
                    logEventHandleErr(event, e, rebarEntity)
                }
            }
        }

        @UniversalHandler(true)
        private fun onExplode(event: EntityExplodeEvent, priority: EventPriority) {
            val rebarEntity = EntityStorage.get(event.entity)
            if (rebarEntity is ExplosiveRebarEntityHandler) {
                try {
                    MultiHandlers.handleEvent(rebarEntity, "onExplode", event, priority)
                } catch (e: Exception) {
                    logEventHandleErr(event, e, rebarEntity)
                }
            }
        }
    }
}