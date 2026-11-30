package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.config.adapter.RebarArgumentConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey

object SendMessageReward : RebarAdvancementReward<SendMessageRewardInstance>(rebarKey("send_message")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): SendMessageRewardInstance {
        return SendMessageRewardInstance(
            key,
            advancementKey,
            options.getOrThrow("key", ConfigAdapter.STRING),
            options.get("arguments", ConfigAdapter.LIST.from(RebarArgumentConfigAdapter), listOf())
        )
    }
}