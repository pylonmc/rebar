package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey

object GrantLootTableReward : RebarAdvancementReward<GrantLootTableRewardInstance>(rebarKey("grant_loot_table")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): GrantLootTableRewardInstance {
        val tableKey = options.getOrThrow("table", ConfigAdapter.NAMESPACED_KEY)
        val lootTable = Bukkit.getLootTable(tableKey)
            ?: throw IllegalArgumentException("Unknown loot table $tableKey")
        return GrantLootTableRewardInstance(key, advancementKey, lootTable)
    }
}
