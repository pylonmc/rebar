package io.github.pylonmc.rebar.logistics.slot

import io.github.pylonmc.rebar.nms.NmsAccessor
import org.bukkit.block.Block
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack

open class VanillaInventoryLogisticSlot @JvmOverloads constructor(val block: Block, val inventory: Inventory, val slot: Int, var dirty: Boolean = false) : LogisticSlot {
    override fun getItemStack(): ItemStack? = inventory.getItem(slot)
    override fun getAmount(): Long = getItemStack()?.amount?.toLong() ?: 0
    override fun getMaxAmount(stack: ItemStack): Long = stack.maxStackSize.toLong()
    override fun set(stack: ItemStack?, amount: Long) {
        inventory.setItem(slot, stack?.asQuantity(amount.toInt()))
        dirty = true
    }
    override fun notifyIfChanged() {
        if (dirty) {
            dirty = false
            NmsAccessor.instance.setChanged(inventory)
        }
    }
}