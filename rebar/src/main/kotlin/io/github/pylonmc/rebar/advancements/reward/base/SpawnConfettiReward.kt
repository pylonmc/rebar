package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import org.bukkit.NamespacedKey

class SpawnConfettiReward(key: NamespacedKey) : RebarAdvancementReward<SpawnConfettiRewardInstance>(key) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): SpawnConfettiRewardInstance {
        return SpawnConfettiRewardInstance(key, advancementKey, options.getOrThrow("amount", ConfigAdapter.INTEGER))
    }
}