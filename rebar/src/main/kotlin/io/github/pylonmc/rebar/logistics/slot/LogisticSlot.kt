package io.github.pylonmc.rebar.logistics.slot

import org.bukkit.inventory.ItemStack

/**
 * Represents a slot in an interface which can have items added or removed.
 */
interface LogisticSlot {

    /**
     * The amount of the returned [ItemStack] does not matter and will not
     * be used at any point. For specifying the item amount, use [getAmount].
     *
     * This allows for arbitrarily large amounts to be set, instead of being
     * constrained by the maximum amount of an ItemStack.
     *
     * WARNING: Callers to this function should not mutate the ItemStack
     * that is returned. This will likely lead to unexpected behaviour.
     */
    fun getItemStack(): ItemStack?

    fun getAmount(): Long

    /**
     * Returns the maximum amount for the given stack (which may not necessarily
     * be the same as the stack returned by [getItemStack]).
     */
    fun getMaxAmount(stack: ItemStack): Long

    fun set(stack: ItemStack?, amount: Long)

    fun canSet(stack: ItemStack?, amount: Long): Boolean = true

    /**
     * After plugins have made any changes to the group containing this slot, this function will be called.
     * It will only do so after all changes have been made, so if multiple [set] calls are made
     * at once, this function will only be called once after all of them have been made.
     *
     * Because this is called after any changes to the group has been made, this method may be called
     * even if this specific slot has not been changed, if you want to notify something whenever this
     * slot has been changed, you should keep track of if this slot is 'dirty' and only notify if it is.
     *
     * In rebar itself this is used to notify vanilla blocks that their inventory has changed, that way
     * comparators, observers, etc., will be notified of the change and update accordingly.
     * @see VanillaInventoryLogisticSlot
     */
    fun notifyIfChanged() {}
}