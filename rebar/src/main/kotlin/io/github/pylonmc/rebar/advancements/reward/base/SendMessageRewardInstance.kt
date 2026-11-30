package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ComponentLike
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

class SendMessageRewardInstance(rewardKey: NamespacedKey,
                                advancementKey: NamespacedKey,
    val messageKey: String,
    val arguments: List<ComponentLike>
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    override fun grant(player: Player) {
        player.sendMessage(
            Component.translatable(messageKey).arguments(arguments)
        )
    }
}