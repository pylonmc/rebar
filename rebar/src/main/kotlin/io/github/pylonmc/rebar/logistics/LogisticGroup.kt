package io.github.pylonmc.rebar.logistics

import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.block.interfaces.NoVanillaInventoryRebarBlock
import io.github.pylonmc.rebar.logistics.slot.*
import org.bukkit.block.*
import org.bukkit.inventory.ItemStack

/**
 * A collection of logistic slots that share the same functionality.
 *
 * For example, a machine might have an 'input' group with 9 slots, a
 * 'catalyst' group with 1 slot, and an 'output' group with 9 slots.
 *
 * When mutating [slots] (the slots themselves, not the list) make
 * sure to call [notifySlotsIfChanged] when appropriate.
 */
class LogisticGroup(
    val slotType: LogisticGroupType,
    val slots: MutableList<LogisticSlot>
) {

    constructor(slotType: LogisticGroupType, vararg slots: LogisticSlot) : this(slotType, slots.toMutableList())

    /**
     * Returns whether the provided item stack can be inserted into any slots
     * within the group.
     *
     * This can be used to only allow certain items to be inserted into this
     * slot (or to prevent certain items from being inserted).
     *
     * Any logic in this function should disregard the stack amount; this is
     * checked separately.
     */
    var filter: ((ItemStack) -> Boolean)? = null

    fun withFilter(filter: (ItemStack) -> Boolean) = apply {
        this.filter = filter
    }

    /**
     * Notifies all slots in this group that they may have been changed. This
     * should be called only after you are done iterating over every slot, and
     * after you've made ALL of your changes. This should not be called after
     * every single change when multiple changes are made at once.
     * @see LogisticSlot.notifyIfChanged
     */
    fun notifySlotsIfChanged() {
        slots.forEach { it.notifyIfChanged() }
    }

    companion object {

        @JvmStatic
        fun getVanillaLogisticSlots(block: Block?): Map<String, LogisticGroup> {
            if (block == null) {
                return mapOf()
            }

            val noVanillaInventoryBlock = BlockStorage.getAs<NoVanillaInventoryRebarBlock>(block)
            if (noVanillaInventoryBlock != null && noVanillaInventoryBlock.disableVanillaLogisticSlots) {
                return mapOf()
            }

            return when (val blockState = block.getState(false)) {
                is Furnace -> mapOf(
                    "input" to LogisticGroup(LogisticGroupType.INPUT, VanillaInventoryLogisticSlot(block, blockState.inventory, 0)),
                    "fuel" to LogisticGroup(LogisticGroupType.INPUT, FurnaceFuelLogisticSlot(block, blockState.inventory, 1)),
                    "output" to LogisticGroup(LogisticGroupType.OUTPUT, VanillaInventoryLogisticSlot(block, blockState.inventory, 2)),
                )
                is BrewingStand -> mapOf(
                    "output" to LogisticGroup(LogisticGroupType.BOTH,
                        BrewingStandPotionLogisticSlot(block, blockState.inventory, 0),
                        BrewingStandPotionLogisticSlot(block, blockState.inventory, 1),
                        BrewingStandPotionLogisticSlot(block, blockState.inventory, 2),
                    ),
                    "input" to LogisticGroup(LogisticGroupType.INPUT, VanillaInventoryLogisticSlot(block, blockState.inventory, 3)),
                    "fuel" to LogisticGroup(LogisticGroupType.INPUT, BrewingStandFuelLogisticSlot(block, blockState.inventory, 4)),
                )
                is ChiseledBookshelf -> {
                    val slots = mutableListOf<LogisticSlot>()
                    for (slot in 0..<blockState.inventory.size) {
                        slots.add(ChiseledBookshelfFuelLogisticSlot(block, blockState.inventory, slot))
                    }
                    mapOf("inventory" to LogisticGroup(LogisticGroupType.BOTH, slots))
                }
                is Jukebox -> mapOf(
                    "inventory" to LogisticGroup(LogisticGroupType.BOTH, JukeboxLogisticSlot(block, blockState.inventory, 0)),
                )
                is Dispenser, is Dropper, is Hopper, is Barrel, is DoubleChest, is Chest, is Shelf, is ShulkerBox -> {
                    val slots = mutableListOf<LogisticSlot>()
                    for (slot in 0..<blockState.inventory.size) {
                        slots.add(VanillaInventoryLogisticSlot(block, blockState.inventory, slot))
                    }
                    mapOf("inventory" to LogisticGroup(LogisticGroupType.BOTH, slots))
                }
                is Crafter -> {
                    val slots = mutableListOf<LogisticSlot>()
                    for (slot in 0..<blockState.inventory.size) {
                        slots.add(CrafterLogisticSlot(block, blockState.inventory, slot))
                    }
                    mapOf("inventory" to LogisticGroup(LogisticGroupType.INPUT, slots))
                }
                else -> mapOf()
            }
        }
    }
}