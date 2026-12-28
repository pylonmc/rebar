package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.config.adapter.RebarArgumentConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

object SendMessageReward : RebarAdvancementReward<SendMessageReward.Instance>(rebarKey("send_message")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            options.getOrThrow("key", ConfigAdapter.STRING),
            options.get("arguments", ConfigAdapter.LIST.from(RebarArgumentConfigAdapter), listOf())
        )
    }

    class Instance(
        advancementKey: NamespacedKey,
        val messageKey: String,
        val arguments: List<ComponentLike>
    ) : AdvancementRewardInstance(SendMessageReward.key, advancementKey) {
        override fun grant(player: Player) {
            player.sendMessage(
                Component.translatable(messageKey).arguments(arguments)
            )
        }
    }
}