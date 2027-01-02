package io.github.pylonmc.rebar.block.ownership

import io.github.pylonmc.rebar.event.PreRebarBlockPlaceEvent
import io.github.pylonmc.rebar.event.RebarBlockBreakEvent
import io.github.pylonmc.rebar.util.position.chunkPosition
import io.github.pylonmc.rebar.util.position.position
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener

object BlockLimitListener : Listener {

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

            if (!RespectPlayerLimits.processedPlacing(key, player)) {
                RespectPlayerLimits.sendError(player, key)
                event.isCancelled = true
                return
            }
        }

        if (respectOwnership.checksChunks) {
            if (!RespectChunkLimits.canPlayerPlace(player, key, event.block.chunkPosition)) {
                RespectChunkLimits.sendError(player, key)
                event.isCancelled = true
                return
            }
        }

        if (respectOwnership.checksPlayer && player != null) {
            RespectPlayerLimits.instance.add(player.uniqueId, key, context.block.position)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private fun onRebarBreak(event: RebarBlockBreakEvent) {
        val pos = event.block.position
        RespectPlayerLimits.processRemoval(event.rebarBlock)
    }
}