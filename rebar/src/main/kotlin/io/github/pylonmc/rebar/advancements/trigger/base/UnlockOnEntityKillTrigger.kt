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
import org.bukkit.event.entity.EntityDeathEvent

object UnlockOnEntityKillTrigger :
    AdvancementTrigger<UnlockOnEntityKillTrigger.Instance>(rebarKey("unlock_on_entity_kill")),
    Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("entity-type-key", ConfigAdapter.NAMESPACED_KEY)
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onEntityKill(event: EntityDeathEvent){
        val killer = event.entity.killer ?: return
        instances.filter { it.entityTypeKey == event.entityType.key }
            .forEach { it.trigger(killer) }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val entityTypeKey: NamespacedKey
    ) : AdvancementTriggerInstance(UnlockOnEntityKillTrigger.key, advancementKey, criteriaKey)
}