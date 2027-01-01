package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.block.BlockPlaceEvent

object UnlockOnBlockPlaceTrigger :
    AdvancementTrigger<UnlockOnBlockPlaceTrigger.Instance>(rebarKey("unlock_on_block_place")),
    Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("block", ConfigAdapter.MULTIBLOCK_COMPONENT)
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onPlaceBlock(event: BlockPlaceEvent){
        instances.filter { it.block.matches(event.block) }
            .forEach { it.trigger(event.player) }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val block: SimpleRebarMultiblock.MultiblockComponent
    ) : AdvancementTriggerInstance(UnlockOnBlockPlaceTrigger.key, advancementKey, criteriaKey)
}