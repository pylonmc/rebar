package io.github.pylonmc.rebar.async.scopes

import io.github.pylonmc.rebar.async.TaskScope
import org.bukkit.entity.Entity
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityRemoveEvent
import java.util.*

class EntityTaskScope(val entity: Entity) : TaskScope {

    override var shouldCancel = false
        private set

    companion object : Listener {

        private val allScopes = Collections.newSetFromMap<EntityTaskScope>(WeakHashMap())

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onEntityLeave(event: EntityRemoveEvent) {
            for (scope in allScopes) {
                if (!scope.shouldCancel && event.entity == scope.entity) {
                    scope.shouldCancel = true
                }
            }
        }
    }
}