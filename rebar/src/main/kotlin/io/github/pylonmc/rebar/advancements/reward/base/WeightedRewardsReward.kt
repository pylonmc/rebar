package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.AdvancementRewardConfigAdapter
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.WeightedSet
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

/**
 * Grants one of several rewards, chosen randomly based on weight. Each entry has a `value`, which is a single reward
 * written like any other reward, and an optional `weight` (default 1):
 *
 * ```yaml
 * rebar:weighted_rewards:
 *   rewards:
 *     - weight: 3
 *       value:
 *         rebar:grant_experience:
 *           amount: 10
 *     - weight: 1
 *       value:
 *         rebar:spawn_confetti:
 *           amount: 50
 * ```
 */
object WeightedRewardsReward : RebarAdvancementReward<WeightedRewardsReward.Instance>(rebarKey("weighted_rewards")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        val rewardsSet = options.getOrThrow(
            "rewards",
            ConfigAdapter.WEIGHTED_SET.from(AdvancementRewardConfigAdapter(advancementKey))
        )
        require(rewardsSet.isNotEmpty()) { "Weighted rewards must contain at least one reward" }
        require(rewardsSet.all { it.weight > 0f }) { "Weighted rewards must all have a weight greater than 0" }

        return Instance(advancementKey, rewardsSet)
    }

    class Instance(
        advancementKey: NamespacedKey,
        val rewardsSet: WeightedSet<AdvancementRewardInstance>
    ) : AdvancementRewardInstance(WeightedRewardsReward.key, advancementKey) {
        override fun grant(player: Player) {
            rewardsSet.getRandom().grant(player)
        }
    }
}