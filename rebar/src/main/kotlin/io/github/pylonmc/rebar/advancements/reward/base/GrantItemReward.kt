package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.item.ItemTypeWrapper
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

object GrantItemReward : RebarAdvancementReward<GrantItemReward.Instance>(rebarKey("grant_item")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            options.getOrThrow("item", ConfigAdapter.ITEM_TYPE_WRAPPER),
            options.get("count", ConfigAdapter.INTEGER, 1)
        )
    }

    class Instance(
        advancementKey: NamespacedKey,
        val item: ItemTypeWrapper,
        val count: Int
    ) : AdvancementRewardInstance(GrantItemReward.key, advancementKey) {
        override fun grant(player: Player) {
            player.give(item.createItemStack(count))
        }
    }
}