package io.github.pylonmc.rebar.advancements.trigger.base

import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.recipe.ingredient.ItemChoice
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.NamespacedKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.inventory.EquipmentSlot

object UnlockOnArmorEquipTrigger :
    AdvancementTrigger<UnlockOnArmorEquipTrigger.Instance>(rebarKey("unlock_on_armor_equip")),
    Listener {
    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("item", ConfigAdapter.ITEM_CHOICE),
            options.getOrThrow("slot", ConfigAdapter.ENUM.from<EquipmentSlot>())
        )
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    fun onArmorChange(event: PlayerArmorChangeEvent) {
        instances
            .filter { it.slot == event.slot }
            .filter { it.armorItem.matches(event.newItem) }
            .forEach {
                it.trigger(event.player)
            }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val armorItem: ItemChoice,
        val slot: EquipmentSlot
    ) : AdvancementTriggerInstance(UnlockOnArmorEquipTrigger.key, advancementKey, criteriaKey)
}