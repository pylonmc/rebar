package io.github.pylonmc.rebar.event

import io.github.pylonmc.rebar.block.RebarBlock
import org.bukkit.event.Event
import org.bukkit.event.HandlerList

/**
 * Called when a Rebar block is either broken or unloaded. Called after the respective break/unload events.
 */
class RebarBlockCeaseExistenceEvent(val rebarBlock: RebarBlock) : Event() {

    val block = rebarBlock.block

    override fun getHandlers(): HandlerList
        = handlerList

    companion object {
	    @JvmStatic
        val handlerList: HandlerList = HandlerList()
    }
}