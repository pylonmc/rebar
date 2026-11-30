package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import org.bukkit.NamespacedKey
import org.bukkit.Sound
import org.bukkit.entity.Player

class PlaySoundRewardInstance(rewardKey: NamespacedKey,
                              advancementKey: NamespacedKey,
                              val sound: Sound,
                              val volume: Float,
                              val pitch: Float
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    override fun grant(player: Player) {
        player.playSound(player.location, sound, volume, pitch)
    }
}