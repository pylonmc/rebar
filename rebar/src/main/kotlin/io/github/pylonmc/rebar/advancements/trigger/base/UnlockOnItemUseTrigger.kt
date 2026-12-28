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
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent

object UnlockOnItemUseTrigger :
    AdvancementTrigger<UnlockOnItemUseTrigger.Instance>(rebarKey("unlock_on_item_use")),
    Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("item", ConfigAdapter.ITEM_CHOICE),
            options.getOrThrow("actions", ConfigAdapter.SET.from(ConfigAdapter.ENUM.from<Action>()))
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onItemUse(event: PlayerInteractEvent){
        instances.filter { it.actions.contains(event.action) }
            .filter { it.item.matches(event.item) }
            .forEach { it.trigger(event.player) }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val item: ItemChoice,
        val actions: Set<Action>
    ) : AdvancementTriggerInstance(UnlockOnItemUseTrigger.key, advancementKey, criteriaKey)
}