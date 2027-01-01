package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent

object UnlockOnJoinTrigger : AdvancementTrigger<AdvancementTriggerInstance>(rebarKey("unlock_on_join")), Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): AdvancementTriggerInstance {
        return AdvancementTriggerInstance(key, advancementKey, criteriaKey)
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val player = event.player
        // The first advancements packet hides toasts and is sent when the player first ticks. Scheduled tasks run
        // before entities tick, so a delay of one tick could still be too early.
        Bukkit.getScheduler().runTaskLater(Rebar, Runnable {
            if (!player.isConnected) return@Runnable
            for (instance in instances) {
                instance.trigger(player)
            }
        }, 2L)
    }
}
