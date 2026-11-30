package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.Registry

object GrantPotionEffectReward : RebarAdvancementReward<GrantPotionEffectRewardInstance>(rebarKey("grant_potion_effect")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): GrantPotionEffectRewardInstance {
        return GrantPotionEffectRewardInstance(
            key,
            advancementKey,
            Registry.POTION_EFFECT_TYPE.get(options.getOrThrow("key", ConfigAdapter.NAMESPACED_KEY))!!,
            options.get("duration", ConfigAdapter.INTEGER, 600),
            options.get("amplifier", ConfigAdapter.INTEGER, 0),
            options.get("isAmbient", ConfigAdapter.BOOLEAN, false),
            options.get("hasParticles", ConfigAdapter.BOOLEAN, true),
            options.get("hasIcon", ConfigAdapter.BOOLEAN, true)
        )
    }

}