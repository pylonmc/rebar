package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.block.BlockChoice
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.event.RebarMultiblockFormEvent
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener

object UnlockOnMultiblockFormTrigger : AdvancementTrigger<UnlockOnMultiblockFormTrigger.Instance>(rebarKey("unlock_on_multiblock_form")), Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("blocks", ConfigAdapter.BLOCK_CHOICE)
        )
    }

    @EventHandler
    private fun handle(event: RebarMultiblockFormEvent){
        instances.filter { it.blocks.matches(event.block) }
            // hold for owner field on block and then use that to get the player to give the criterion to .forEach { it.trigger(event.player) }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val blocks: BlockChoice
    ) : AdvancementTriggerInstance(UnlockOnMultiblockFormTrigger.key, advancementKey, criteriaKey)
}