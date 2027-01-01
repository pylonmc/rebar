package io.github.pylonmc.rebar.logistics.slot

import org.bukkit.block.Block
import org.bukkit.block.Crafter
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

class CrafterLogisticSlot(block: Block, inventory: Inventory, slot: Int) : VanillaInventoryLogisticSlot(block, inventory, slot) {
    override fun getMaxAmount(stack: ItemStack): Long {
        val crafter = block.state as? Crafter ?: return 0
        if (crafter.isSlotDisabled(slot)) {
            return 0
        }

        val amount = getAmount()
        if (amount <= 0) {
            return 1
        }

        for (otherSlot in 0..<inventory.size) {
            if (otherSlot == slot || crafter.isSlotDisabled(otherSlot)) continue
            val otherAmount = inventory.getItem(otherSlot)?.amount ?: 0
            if (otherAmount < amount) {
                return 0
            }
        }
        return (amount + 1).coerceAtMost(stack.maxStackSize.toLong())
    }
}