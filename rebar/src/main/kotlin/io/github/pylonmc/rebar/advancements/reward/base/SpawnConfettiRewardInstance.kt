package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.util.ConfettiParticle
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

class SpawnConfettiRewardInstance(rewardKey: NamespacedKey,
                                  advancementKey: NamespacedKey,
    val amount: Int
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    override fun grant(player: Player) {
        ConfettiParticle.spawnMany(player.location, amount)
    }
}