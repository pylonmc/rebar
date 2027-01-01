package io.github.pylonmc.rebar.advancements

import com.destroystokyo.paper.event.player.PlayerAdvancementCriterionGrantEvent
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.papermc.paper.event.player.PlayerAdvancementCriterionRevokeEvent
import io.papermc.paper.event.player.PlayerAdvancementRevokeEvent
import io.papermc.paper.event.server.ServerResourcesReloadedEvent
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerAdvancementDoneEvent
import org.bukkit.event.player.PlayerJoinEvent

object AdvancementsListener : Listener {
    @EventHandler(priority = EventPriority.LOWEST)
    private fun handle(event: ServerResourcesReloadedEvent) {
        AdvancementsManager.reregisterAdvancements()
    }

    @EventHandler(priority = EventPriority.LOWEST)
    private fun handle(event: PlayerJoinEvent) {
        AdvancementProgressManager.restore(event.player, RebarRegistry.ADVANCEMENTS)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private fun handle(event: PlayerAdvancementCriterionGrantEvent) {
        val advancement = RebarAdvancement.fromVanilla(event.advancement) ?: return
        val currentPdcData = event.player.persistentDataContainer.get(
            advancement.dataKey
        ) ?: AdvancementPlayerData(advancement.key, mutableSetOf(), false)
        currentPdcData.completedCriteria.add(event.criterion)
        event.player.persistentDataContainer.set(advancement.dataKey, currentPdcData)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    private fun handle(event: PlayerAdvancementCriterionRevokeEvent) {
        val advancement = RebarAdvancement.fromVanilla(event.advancement) ?: return
        val currentPdcData = event.player.persistentDataContainer.get(
            advancement.dataKey
        ) ?: AdvancementPlayerData(advancement.key, mutableSetOf(), false)
        // Only criteria in the saved progress count, so that a restore revoking a stale vanilla one changes nothing
        val owned = currentPdcData.completedCriteria.remove(event.criterion)
        // The criterion hasn't been removed from vanilla's progress yet
        val remaining = event.player.getAdvancementProgress(event.advancement).awardedCriteria - event.criterion
        val staysDone = advancement.requirements.all { group -> group.any { it in remaining } }
        event.player.persistentDataContainer.set(
            advancement.dataKey,
            if (owned && !staysDone) currentPdcData.copy(completed = false) else currentPdcData
        )
    }

    // Only fired when a revoke goes through and leaves the advancement no longer completed. Clearing the flag means
    // the rewards are granted again on the next completion.
    @EventHandler(priority = EventPriority.MONITOR)
    private fun handle(event: PlayerAdvancementRevokeEvent) {
        val advancement = RebarAdvancement.fromVanilla(event.advancement) ?: return
        val currentPdcData = event.player.persistentDataContainer.get(advancement.dataKey) ?: return
        event.player.persistentDataContainer.set(advancement.dataKey, currentPdcData.copy(completed = false))
    }

    // Restoring lost progress re-completes advancements the player already had, so don't announce them again.
    // Paper only broadcasts the message if it is still non-null after this event. HIGHEST rather than MONITOR
    // because this changes the event, and late so that other plugins can't set the message again afterwards.
    @EventHandler(priority = EventPriority.HIGHEST)
    private fun suppressRestoredAnnouncement(event: PlayerAdvancementDoneEvent) {
        if (AdvancementProgressManager.isRestoring(event.player)) {
            event.message(null)
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    private fun handle(event: PlayerAdvancementDoneEvent) {
        val advancement = RebarAdvancement.fromVanilla(event.advancement) ?: return
        val advancementPdcData = event.player.persistentDataContainer.get(advancement.dataKey)
        if (advancementPdcData != null && advancementPdcData.completed) return
        event.player.persistentDataContainer.set(
            advancement.dataKey,
            AdvancementPlayerData(advancement.key, advancementPdcData?.completedCriteria ?: mutableSetOf(), true)
        )
        // After saving, so that a reward that revokes this advancement isn't overwritten
        advancement.grantRewards(event.player)
    }
}
