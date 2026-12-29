package io.github.pylonmc.rebar.block.ownership

import io.github.pylonmc.rebar.event.PreRebarBlockPlaceEvent
import io.github.pylonmc.rebar.event.RebarBlockBreakEvent
import io.github.pylonmc.rebar.util.position.chunkPosition
import io.github.pylonmc.rebar.util.position.position
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener

object OwnershipListener : Listener {

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private fun onRebarPlace(event: PreRebarBlockPlaceEvent) {
        val key = event.blockSchema.key
        val context = event.context

        if (context.respectBlockLimits == RespectOwnership.NONE) return
        val player = context.player
        val respectOwnership = context.respectBlockLimits

        if (respectOwnership.checksPlayer) {
            if (player == null) {
                event.isCancelled = true
                return
            }

            if (!RebarPlayerOwnership.processedPlacing(key, player)) {
                RebarPlayerOwnership.sendError(player, key)
                event.isCancelled = true
                return
            }
        }

        if (respectOwnership.checksChunks) {
            if (!RebarChunkOwnership.processedPlacing(key, event.block.chunkPosition, player)) {
                RebarChunkOwnership.sendError(player, key)
                event.isCancelled = true
                return
            }
        }

        if (respectOwnership.checksPlayer && player != null) {
            RebarPlayerOwnership.getOwnership().add(player.uniqueId, key, context.block.position)
        }

        if (respectOwnership.checksChunks) {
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