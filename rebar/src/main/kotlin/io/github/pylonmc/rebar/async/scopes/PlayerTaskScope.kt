package io.github.pylonmc.rebar.async.scopes

import io.github.pylonmc.rebar.async.TaskScope
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import java.util.*

class PlayerTaskScope(val player: Player) : TaskScope {

    override var shouldCancel = false
        private set

    companion object : Listener {

        private val allScopes = Collections.newSetFromMap<PlayerTaskScope>(WeakHashMap())

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onPlayerLeave(event: PlayerQuitEvent) {
            for (scope in allScopes) {
                if (!scope.shouldCancel && event.player == scope.player) {
                    scope.shouldCancel = true
                }
            }
        }
    }
}