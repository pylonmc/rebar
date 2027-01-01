package io.github.pylonmc.rebar.advancements.reward.base

import io.github.pylonmc.rebar.advancements.reward.AdvancementRewardInstance
import io.github.pylonmc.rebar.advancements.reward.RebarAdvancementReward
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.i18n.RebarArgument
import io.github.pylonmc.rebar.item.research.Research.Companion.addResearch
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.rebarKey
import net.kyori.adventure.text.Component
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player

object GrantResearchReward : RebarAdvancementReward<GrantResearchReward.Instance>(rebarKey("grant_research")) {
    override fun createRewardInstance(
        advancementKey: NamespacedKey,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey, options.getOrThrow("key", ConfigAdapter.NAMESPACED_KEY))
    }

    class Instance(
        advancementKey: NamespacedKey,
        val researchKey: NamespacedKey
    ) : AdvancementRewardInstance(GrantResearchReward.key, advancementKey) {
        override fun grant(player: Player) {
            val research = RebarRegistry.RESEARCHES[researchKey]
            if(research == null){
                player.sendMessage(Component.translatable("rebar.message.advancements.failed_to_give_research_advancement_reward").arguments(
                    RebarArgument.of("research-key", researchKey.toString())
                ))
                return
            }
            player.addResearch(research, true)
        }
    }
}