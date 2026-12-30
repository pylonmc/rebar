package io.github.pylonmc.rebar.async.scopes

import io.github.pylonmc.rebar.async.TaskScope
import org.bukkit.World
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.world.WorldUnloadEvent
import java.util.*

class WorldTaskScope(val world: World) : TaskScope {

    override var shouldCancel = false
        private set

    companion object : Listener {

        private val allScopes = Collections.newSetFromMap<WorldTaskScope>(WeakHashMap())

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onWorldUnload(event: WorldUnloadEvent) {
            for (scope in allScopes) {
                if (!scope.shouldCancel && event.world == scope.world) {
                    scope.shouldCancel = true
                }
            }
        }
    }
}