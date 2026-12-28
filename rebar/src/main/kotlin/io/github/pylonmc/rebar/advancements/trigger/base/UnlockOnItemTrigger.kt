package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

/**
 * Awards criteria to players holding enough of an item. Run this periodically to check for them.
 */
class UnlockOnItemTrigger(key: NamespacedKey) : AdvancementTrigger<UnlockOnItemTriggerInstance>(key), Runnable {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): UnlockOnItemTriggerInstance {
        return UnlockOnItemTriggerInstance(
            key,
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
}
