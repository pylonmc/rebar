package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import org.bukkit.NamespacedKey
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player
import org.bukkit.loot.LootContext
import org.bukkit.loot.LootTable
import java.util.concurrent.ThreadLocalRandom

class GrantLootTableRewardInstance(rewardKey: NamespacedKey,
                                   advancementKey: NamespacedKey,
    val lootTable: LootTable
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    override fun grant(player: Player) {
        val context = LootContext.Builder(player.location)
            .lootedEntity(player)
            .luck(player.getAttribute(Attribute.LUCK)?.value?.toFloat() ?: 0F)
            .build()

        val items = lootTable.populateLoot(ThreadLocalRandom.current(), context)
        items.forEach{ player.give(it) }
    }
}