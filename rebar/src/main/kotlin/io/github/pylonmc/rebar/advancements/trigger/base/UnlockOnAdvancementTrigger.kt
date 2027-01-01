package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerAdvancementDoneEvent

object UnlockOnAdvancementTrigger :
    AdvancementTrigger<UnlockOnAdvancementTrigger.Instance>(rebarKey("unlock_on_advancement")),
    Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("advancement-key", ConfigAdapter.NAMESPACED_KEY)
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handleAdvancementUnlock(event: PlayerAdvancementDoneEvent) {
        for (instance in instances) {
            if (instance.unlockingAdvancementKey != event.advancement.key) continue;
            instance.trigger(event.player)
        }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val unlockingAdvancementKey: NamespacedKey
    ) : AdvancementTriggerInstance(UnlockOnAdvancementTrigger.key, advancementKey, criteriaKey)
}