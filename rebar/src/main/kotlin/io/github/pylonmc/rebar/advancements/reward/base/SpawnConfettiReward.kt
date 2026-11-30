package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey

class SpawnConfettiReward() : RebarAdvancementReward<SpawnConfettiRewardInstance>(rebarKey("spawn_confetti")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): SpawnConfettiRewardInstance {
        return SpawnConfettiRewardInstance(key, advancementKey, options.getOrThrow("amount", ConfigAdapter.INTEGER))
    }
}