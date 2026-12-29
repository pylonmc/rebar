package io.github.pylonmc.rebar.block.ownership

import io.github.pylonmc.rebar.block.RebarBlockProcessingResult
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.event.PreRebarBlockPlaceEvent
import io.github.pylonmc.rebar.event.RebarBlockBreakEvent
import io.github.pylonmc.rebar.util.position.position
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener

object OwnershipListener : Listener {

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private fun onRebarPlace(event: PreRebarBlockPlaceEvent) {
        val key = event.blockSchema.key
        val context = event.context
        if (context !is BlockCreateContext.PlayerPlace) return

        val playerCheck = RebarPlayerOwnership.processedPlacing(key, context)
        if (playerCheck == RebarBlockProcessingResult.DENY) {
            RebarPlayerOwnership.sendError(context.player, key)
            event.isCancelled = true
        }

        val chunkCheck = RebarChunkOwnership.processedPlacing(key, context)
        if (chunkCheck == RebarBlockProcessingResult.DENY) {
            RebarChunkOwnership.sendError(context.player, key)
            event.isCancelled = true
        }

        if (playerCheck == chunkCheck && playerCheck == RebarBlockProcessingResult.ALLOW) {
            val player = context.player
            RebarPlayerOwnership.getOwnership().add(player.uniqueId, key, context.block.position)
            RebarChunkOwnership.getOwnership().add(key, context.block.position)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private fun onRebarBreak(event: RebarBlockBreakEvent) {
        val pos = event.block.position
        RebarPlayerOwnership.processRemoval(pos)
        RebarChunkOwnership.processRemoval(pos)
    }
}