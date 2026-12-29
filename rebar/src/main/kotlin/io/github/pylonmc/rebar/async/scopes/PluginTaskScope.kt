package io.github.pylonmc.rebar.async.scopes

import io.github.pylonmc.rebar.async.TaskScope
import org.bukkit.Bukkit
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.server.PluginDisableEvent
import org.bukkit.plugin.Plugin

class PluginTaskScope(val plugin: Plugin) : TaskScope, Listener {

    override var shouldCancel = false
        private set

    init {
        Bukkit.getPluginManager().registerEvents(this, plugin)
    }

    @EventHandler
    private fun onPluginDisable(@Suppress("UNUSED_PARAMETER") event: PluginDisableEvent) {
        shouldCancel = true
        PluginDisableEvent.getHandlerList().unregister(this)
    }
}