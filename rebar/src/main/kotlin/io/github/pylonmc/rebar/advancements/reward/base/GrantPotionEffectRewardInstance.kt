package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

class GrantPotionEffectRewardInstance(rewardKey: NamespacedKey,
                                      advancementKey: NamespacedKey,
    val effectType: PotionEffectType,
    val duration: Int,
    val amplifier: Int,
    val isAmbient: Boolean,
    val hasParticles: Boolean,
    val hasIcon: Boolean
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    override fun grant(player: Player) {
        val effect = PotionEffect(effectType, duration, amplifier, isAmbient, hasParticles, hasIcon)
        player.addPotionEffect(effect)
    }
}