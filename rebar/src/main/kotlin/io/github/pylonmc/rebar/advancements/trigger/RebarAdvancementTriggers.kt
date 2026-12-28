package io.github.pylonmc.rebar.advancements.trigger

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.advancements.trigger.base.UnlockOnItemTrigger
import io.github.pylonmc.rebar.advancements.trigger.base.UnlockOnJoinTrigger
import io.github.pylonmc.rebar.config.RebarConfig
import org.bukkit.Bukkit

object RebarAdvancementTriggers {
    @JvmField
    val ON_JOIN = UnlockOnJoinTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_JOIN, Rebar)
        ON_JOIN.register()
    }

    @JvmField
    val ON_ITEM = UnlockOnItemTrigger

    init {
        Bukkit.getScheduler().runTaskTimer(Rebar, ON_ITEM, 0L, RebarConfig.ADVANCEMENTS_INVENTORY_TICKER_BASE_RATE)
        ON_ITEM.register()
    }

    fun init() {

    }
}