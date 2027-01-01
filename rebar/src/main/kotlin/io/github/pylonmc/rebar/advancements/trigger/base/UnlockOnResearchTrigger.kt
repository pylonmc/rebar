package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.event.RebarResearchRevokeEvent
import io.github.pylonmc.rebar.event.RebarResearchUnlockEvent
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

object UnlockOnResearchTrigger : AdvancementTrigger<UnlockOnResearchTrigger.Instance>(rebarKey("unlock_on_research")), Listener {
    private var instancesByResearch: Map<NamespacedKey, List<Instance>>? = null

    override fun onInstancesChanged() {
        instancesByResearch = null
    }

    private fun buildIndex(): Map<NamespacedKey, List<Instance>> =
        instances.groupBy { it.researchKey }

    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("key", ConfigAdapter.NAMESPACED_KEY)
        )
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val researchKey: NamespacedKey
    ) : AdvancementTriggerInstance(UnlockOnResearchTrigger.key, advancementKey, criteriaKey)

    @EventHandler
    private fun handleResearchUnlock(event: RebarResearchUnlockEvent){
        if(instancesByResearch == null){
            instancesByResearch = buildIndex()
        }
        instancesByResearch!![event.research.key]?.forEach { it.trigger(event.player) }
    }

    @EventHandler
    private fun handleResearchRevoke(event: RebarResearchRevokeEvent){
        if(instancesByResearch == null){
            instancesByResearch = buildIndex()
        }
        instancesByResearch!![event.research.key]?.forEach { it.revoke(event.player) }
    }
}