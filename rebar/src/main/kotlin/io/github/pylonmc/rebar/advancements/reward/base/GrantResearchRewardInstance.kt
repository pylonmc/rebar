package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.item.research.addResearch
import io.github.pylonmc.rebar.registry.RebarRegistry
import net.kyori.adventure.text.Component
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

class GrantResearchRewardInstance(rewardKey: NamespacedKey,
                                  advancementKey: NamespacedKey,
    val researchKey: NamespacedKey
) : AdvancementRewardInstance(rewardKey, advancementKey) {
    private val FAILED_TO_GIVE_RESEARCH_MSG = Component.translatable("rebar.message.failed_to_give_research_advancement_reward")
    override fun grant(player: Player) {
        val research = RebarRegistry.RESEARCHES[researchKey]
        if(research == null){
            player.sendMessage(FAILED_TO_GIVE_RESEARCH_MSG.arguments(
                RebarArgument.of("research-key", researchKey.toString())
            ))
            return
        }
        player.addResearch(research, true)
    }
}