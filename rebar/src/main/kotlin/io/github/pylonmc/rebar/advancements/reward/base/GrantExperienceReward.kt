package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

object GrantExperienceReward : RebarAdvancementReward<GrantExperienceReward.Instance>(rebarKey("grant_experience"))  {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey, options.getOrThrow("amount", ConfigAdapter.INTEGER))
    }

    class Instance(
        advancementKey: NamespacedKey,
        val amount: Int
    ) : AdvancementRewardInstance(GrantExperienceReward.key, advancementKey) {
        override fun grant(player: Player) {
            player.giveExp(amount)
        }
    }
}