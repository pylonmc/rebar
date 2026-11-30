package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey

object GrantItemReward : RebarAdvancementReward<GrantItemRewardInstance>(rebarKey("grant_item")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): GrantItemRewardInstance {
        return GrantItemRewardInstance(
            key,
            advancementKey,
            options.getOrThrow("item", ConfigAdapter.ITEM_TYPE_WRAPPER),
            options.get("count", ConfigAdapter.INTEGER, 1)
        )
    }
}