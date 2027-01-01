package io.github.pylonmc.rebar.block.interfaces

import org.bukkit.event.EventPriority
import org.bukkit.event.inventory.InventoryMoveItemEvent
import org.bukkit.event.inventory.InventoryOpenEvent

/**
 * A [VanillaInventoryRebarBlockHandler] that cancels all inventory open and move events, effectively preventing any vanilla interaction with the container.
 * Also prevents [LogisticGroup.getVanillaLogisticSlots] from working on the block by default.
 */
interface NoVanillaInventoryRebarBlock : VanillaInventoryRebarBlockHandler {
    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("disableVanillaLogisticSlots")
    val disableVanillaLogisticSlots: Boolean
        get() = true

    override fun onInventoryOpen(event: InventoryOpenEvent, priority: EventPriority) = event.run { isCancelled = true }
    override fun onItemMoveTo(event: InventoryMoveItemEvent, priority: EventPriority) = event.run { isCancelled = true }
    override fun onItemMoveFrom(event: InventoryMoveItemEvent, priority: EventPriority) = event.run { isCancelled = true }
}