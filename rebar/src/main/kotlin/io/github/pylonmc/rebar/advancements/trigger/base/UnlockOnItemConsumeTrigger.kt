package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerItemConsumeEvent

object UnlockOnItemConsumeTrigger :
    AdvancementTrigger<UnlockOnItemConsumeTrigger.Instance>(rebarKey("unlock_on_item_consume")),
    Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey, criteriaKey,
            options.getOrThrow("item", ConfigAdapter.ITEM_CHOICE)
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun handlePlayerConsumeItem(event: PlayerItemConsumeEvent) {
        for (trigger in instances) {
            if (trigger.itemChoice.matches(event.item)) {
                trigger.trigger(event.player)
            }
        }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val itemChoice: ItemChoice
    ) : AdvancementTriggerInstance(UnlockOnItemConsumeTrigger.key, advancementKey, criteriaKey)
}