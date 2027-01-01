package io.github.pylonmc.rebar.event

import io.github.pylonmc.rebar.item.research.Research
import org.bukkit.entity.Player
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called after a [Research] is removed from a player
 */
class RebarResearchRevokeEvent(val player: Player, val research: Research) : Event() {
    override fun getHandlers(): HandlerList
        = handlerList

    companion object {
        @JvmStatic
        val handlerList: HandlerList = HandlerList()
    }
}