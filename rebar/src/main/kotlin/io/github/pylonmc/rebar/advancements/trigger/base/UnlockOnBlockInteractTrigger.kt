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
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot

object UnlockOnBlockInteractTrigger :
    AdvancementTrigger<UnlockOnBlockInteractTrigger.Instance>(rebarKey("unlock_on_block_interact")),
    Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("block", ConfigAdapter.MULTIBLOCK_COMPONENT),
            options.getOrThrow("actions", ConfigAdapter.SET.from(ConfigAdapter.ENUM.from<Action>()))
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onInteract(event: PlayerInteractEvent) {
        if(event.hand != EquipmentSlot.HAND) return
        if(!event.hasBlock()) return
        instances.filter { it.actions.contains(event.action) }
            .filter { it.block.matches(event.clickedBlock!!) }
            .forEach { it.trigger(event.player) }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val block: SimpleRebarMultiblock.MultiblockComponent,
        val actions: Set<Action>
    ) : AdvancementTriggerInstance(UnlockOnBlockInteractTrigger.key, advancementKey, criteriaKey)
}