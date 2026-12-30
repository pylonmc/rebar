package io.github.pylonmc.rebar.async.scopes

import io.github.pylonmc.rebar.async.TaskScope
import io.github.pylonmc.rebar.util.position.ChunkPosition
import io.github.pylonmc.rebar.util.position.position
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.world.ChunkUnloadEvent
import java.util.*

class ChunkTaskScope(val chunk: ChunkPosition) : TaskScope {

    override var shouldCancel = false
        private set

    companion object : Listener {

        private val allScopes = Collections.newSetFromMap<ChunkTaskScope>(WeakHashMap())

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onChunkUnload(event: ChunkUnloadEvent) {
            val pos = event.chunk.position
            for (scope in allScopes) {
                if (!scope.shouldCancel && pos == scope.chunk) {
                    scope.shouldCancel = true
                }
            }
        }
    }
}