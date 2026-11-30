package io.github.pylonmc.rebar.config.adapter

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.registry.RebarRegistry
import org.bukkit.NamespacedKey
import java.lang.reflect.Type

/**
 * Parses a single reward of the advancement [advancementKey]: either a bare reward type key, or a reward type key
 * mapped to its options.
 *
 * ```yaml
 * rebar:grant_experience:
 *   amount: 10
 * ```
 *
 * To parse the `rewards` of an advancement, wrap this in [ConfigAdapter.LIST]. That accepts either a list
 * (`- rebar:grant_experience: ...`), or a map of reward type keys to options.
 */
class AdvancementRewardConfigAdapter(private val advancementKey: NamespacedKey) :
    ConfigAdapter<AdvancementRewardInstance> {

    override val type: Type = AdvancementRewardInstance::class.java

    override fun convert(value: Any): AdvancementRewardInstance {
        // ListConfigAdapter turns the map form of a list into (key, options) pairs
        val (rawRewardKey, options) = if (value is Pair<*, *>) {
            value.first.toString() to value.second
        } else {
            AdvancementCriteriaConfigAdapter.keyedEntries(listOf(value)).single()
        }

        val rewardKey = NamespacedKey.fromString(rawRewardKey)
            ?: throw IllegalArgumentException("'$rawRewardKey' is not a valid reward type key")
        val reward = RebarRegistry.ADVANCEMENT_REWARDS[rewardKey]
            ?: throw IllegalArgumentException("Unknown advancement reward type $rewardKey")
        return reward.createRewardInstance(
            advancementKey,
            AdvancementCriteriaConfigAdapter.entryOptions(rawRewardKey, options)
        )
    }
}
