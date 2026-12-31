package io.github.pylonmc.rebar.item.interfaces

import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.item.RebarItem
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.jetbrains.annotations.ApiStatus

/**
 * An item should implement this interface to tick when a player has the item in their inventory
 */
interface InventoryTickerRebarItem {
    /**
     * Called when the item is detected in the player's inventory.
     * Will be called at [baseTickInterval] * [RebarConfig.INVENTORY_TICKER_BASE_RATE]
     * @param player The player whose inventory the item was in
     * @param slot The slot of this item in the player's inventory
     */
    fun onTick(player: Player, slot: Int)

    /** Determines the rate at which the [onTick] method will be called.
     * [onTick] will be called at [baseTickInterval] * [RebarConfig.INVENTORY_TICKER_BASE_RATE]
     */
    val baseTickInterval: Long

    val secondsPerTick: Double
        @ApiStatus.NonExtendable
        get() = (baseTickInterval * RebarConfig.INVENTORY_TICKER_BASE_RATE) / 20.0

    companion object : Runnable {
        private var count = 0L
        override fun run() {
            for (player in Bukkit.getOnlinePlayers()) {
                val inventory = player.inventory
                for (slot in 0 until inventory.size) {
                    val item = inventory.getItem(slot)
                    val rebarItem = RebarItem.fromStack(item, InventoryTickerRebarItem::class.java)
                    if (rebarItem is InventoryTickerRebarItem && count % rebarItem.baseTickInterval == 0L) {
                        rebarItem.onTick(player, slot)
                    }
                }
            }
            count += 1L
        }
    }
}