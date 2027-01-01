package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.entity.Player
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType

object GrantPotionEffectReward :
    RebarAdvancementReward<GrantPotionEffectReward.Instance>(rebarKey("grant_potion_effect")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            Registry.POTION_EFFECT_TYPE.get(options.getOrThrow("key", ConfigAdapter.NAMESPACED_KEY))!!,
            options.get("duration", ConfigAdapter.INTEGER, 600),
            options.get("amplifier", ConfigAdapter.INTEGER, 0),
            options.get("isAmbient", ConfigAdapter.BOOLEAN, false),
            options.get("hasParticles", ConfigAdapter.BOOLEAN, true),
            options.get("hasIcon", ConfigAdapter.BOOLEAN, true)
        )
    }

    class Instance(
        advancementKey: NamespacedKey,
        val effectType: PotionEffectType,
        val duration: Int,
        val amplifier: Int,
        val isAmbient: Boolean,
        val hasParticles: Boolean,
        val hasIcon: Boolean
    ) : AdvancementRewardInstance(GrantPotionEffectReward.key, advancementKey) {
        override fun grant(player: Player) {
            val effect = PotionEffect(effectType, duration, amplifier, isAmbient, hasParticles, hasIcon)
            player.addPotionEffect(effect)
        }
    }
}