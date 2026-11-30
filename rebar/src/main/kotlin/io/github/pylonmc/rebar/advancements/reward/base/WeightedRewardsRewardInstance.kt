package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.util.WeightedSet
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

class WeightedRewardsRewardInstance(rewardKey: NamespacedKey,
                                    advancementKey: NamespacedKey,
    val rewardsSet: WeightedSet<AdvancementRewardInstance>
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    override fun grant(player: Player) {
        rewardsSet.getRandom().grant(player)
    }
}