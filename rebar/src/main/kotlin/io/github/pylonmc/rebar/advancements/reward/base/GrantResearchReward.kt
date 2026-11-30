package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey

object GrantResearchReward : RebarAdvancementReward<GrantResearchRewardInstance>(rebarKey("grant_research")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): GrantResearchRewardInstance {
        return GrantResearchRewardInstance(key, advancementKey, options.getOrThrow("key", ConfigAdapter.NAMESPACED_KEY))
    }
}