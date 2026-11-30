package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.Registry

object PlaySoundReward : RebarAdvancementReward<PlaySoundRewardInstance>(rebarKey("play_sound")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): PlaySoundRewardInstance {
        return PlaySoundRewardInstance(key, advancementKey,
            Registry.SOUNDS.get(options.getOrThrow("key", ConfigAdapter.NAMESPACED_KEY))!!,
            options.get("volume", ConfigAdapter.FLOAT, 1.0f),
            options.get("pitch", ConfigAdapter.FLOAT, 1.0f)
        )
    }
}