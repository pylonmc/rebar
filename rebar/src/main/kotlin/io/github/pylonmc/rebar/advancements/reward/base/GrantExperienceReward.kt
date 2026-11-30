package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey

class GrantExperienceReward() : RebarAdvancementReward<GrantExperienceRewardInstance>(rebarKey("grant_experience"))  {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): GrantExperienceRewardInstance {
        return GrantExperienceRewardInstance(key, advancementKey, options.getOrThrow("amount", ConfigAdapter.INTEGER))
    }
}