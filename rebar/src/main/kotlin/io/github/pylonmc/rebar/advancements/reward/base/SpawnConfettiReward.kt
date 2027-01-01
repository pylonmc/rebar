package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.ConfettiParticle
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

object SpawnConfettiReward : RebarAdvancementReward<SpawnConfettiReward.Instance>(rebarKey("spawn_confetti")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey, options.getOrThrow("amount", ConfigAdapter.INTEGER))
    }

    class Instance(
        advancementKey: NamespacedKey,
        val amount: Int
    ) : AdvancementRewardInstance(SpawnConfettiReward.key, advancementKey) {
        override fun grant(player: Player) {
            ConfettiParticle.spawnMany(player.location, amount)
        }
    }
}