package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

/**
 * Awards criteria to players holding enough of an item. Run this periodically to check for them.
 */
object UnlockOnItemTrigger : AdvancementTrigger<UnlockOnItemTrigger.Instance>(rebarKey("unlock_on_item")), Runnable {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("item", ConfigAdapter.ITEM_CHOICE)
        )
    }

    override fun run() {
        for (player in Bukkit.getOnlinePlayers()) {
            scan(player)
        }
    }

    private fun scan(player: Player) {
        // Checked for every instance before triggering any so rewards aren't considered in the check
        val satisfied = instances.filter { instance ->
            val choice = instance.itemChoice
            player.inventory.sumOf { if (choice.matchesIgnoringAmount(it)) it!!.amount else 0 } >= choice.amount
        }
        for (instance in satisfied) {
            instance.trigger(player)
        }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val itemChoice: ItemChoice
    ) : AdvancementTriggerInstance(UnlockOnItemTrigger.key, advancementKey, criteriaKey)
}