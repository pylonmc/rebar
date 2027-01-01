package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import java.util.concurrent.ThreadLocalRandom
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player
import org.bukkit.loot.LootContext
import org.bukkit.loot.LootTable

object GrantLootTableReward : RebarAdvancementReward<GrantLootTableReward.Instance>(rebarKey("grant_loot_table")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        val tableKey = options.getOrThrow("table", ConfigAdapter.NAMESPACED_KEY)
        val lootTable = Bukkit.getLootTable(tableKey)
            ?: throw IllegalArgumentException("Unknown loot table $tableKey")
        return Instance(
            advancementKey, lootTable)
    }

    class Instance(
        advancementKey: NamespacedKey,
        val lootTable: LootTable
    ) : AdvancementRewardInstance(GrantLootTableReward.key, advancementKey) {
        override fun grant(player: Player) {
            val context = LootContext.Builder(player.location)
                .lootedEntity(player)
                .luck(player.getAttribute(Attribute.LUCK)?.value?.toFloat() ?: 0F)
                .build()

            val items = lootTable.populateLoot(ThreadLocalRandom.current(), context)
            items.forEach{ player.give(it) }
        }
    }
}