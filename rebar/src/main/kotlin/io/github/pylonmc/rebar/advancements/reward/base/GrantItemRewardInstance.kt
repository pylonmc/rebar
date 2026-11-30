package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.item.ItemTypeWrapper
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

class GrantItemRewardInstance(rewardKey: NamespacedKey,
                              advancementKey: NamespacedKey,
    val item: ItemTypeWrapper,
    val count: Int
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    override fun grant(player: Player) {
        player.give(item.createItemStack(count))
    }
}