package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.Sound
import org.bukkit.entity.Player

object PlaySoundReward : RebarAdvancementReward<PlaySoundReward.Instance>(rebarKey("play_sound")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            Registry.SOUNDS.get(options.getOrThrow("key", ConfigAdapter.NAMESPACED_KEY))!!,
            options.get("volume", ConfigAdapter.FLOAT, 1.0f),
            options.get("pitch", ConfigAdapter.FLOAT, 1.0f)
        )
    }

    class Instance(
        advancementKey: NamespacedKey,
        val sound: Sound,
        val volume: Float,
        val pitch: Float
    ) : AdvancementRewardInstance(PlaySoundReward.key, advancementKey) {
        override fun grant(player: Player) {
            player.playSound(player.location, sound, volume, pitch)
        }
    }
}