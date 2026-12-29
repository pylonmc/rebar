package io.github.pylonmc.rebar.async.scopes

import io.github.pylonmc.rebar.async.TaskScope
import io.github.pylonmc.rebar.block.RebarBlock
import io.github.pylonmc.rebar.event.RebarBlockRemoveEvent
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import java.util.*

class RebarBlockTaskScope(val block: RebarBlock) : TaskScope {

    override var shouldCancel = false
        private set

    companion object : Listener {

        private val allScopes = Collections.newSetFromMap<RebarBlockTaskScope>(WeakHashMap())

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onRemove(event: RebarBlockRemoveEvent) {
            for (scope in allScopes) {
                if (!scope.shouldCancel && event.rebarBlock == scope.block) {
                    scope.shouldCancel = true
                }
            }
        }
    }
}