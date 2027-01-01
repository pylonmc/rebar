package io.github.pylonmc.rebar.advancements.trigger

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.advancements.trigger.base.*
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

    @JvmField
    val ON_ADVANCEMENT = UnlockOnAdvancementTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_ADVANCEMENT, Rebar)
        ON_ADVANCEMENT.register()
    }

    @JvmField
    val ON_ENTER_WORLD = UnlockOnEnterWorldTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_ENTER_WORLD, Rebar)
        ON_ENTER_WORLD.register()
    }

    @JvmField
    val ON_PLAYER_STATISTIC = UnlockOnPlayerStatisticTrigger

    init {
        Bukkit.getScheduler()
            .runTaskTimer(Rebar, ON_PLAYER_STATISTIC, 0L, RebarConfig.ADVANCEMENTS_STATISTICS_TICKER_BASE_RATE)
        ON_PLAYER_STATISTIC.register()
    }

    @JvmField
    val ON_ITEM_CONSUME = UnlockOnItemConsumeTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_ITEM_CONSUME, Rebar)
        ON_ITEM_CONSUME.register()
    }

    @JvmField
    val ON_ARMOR_EQUIP = UnlockOnArmorEquipTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_ARMOR_EQUIP, Rebar)
        ON_ARMOR_EQUIP.register()
    }

    @JvmField
    val ON_ITEM_BREAK = UnlockOnItemBreakTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_ITEM_BREAK, Rebar)
        ON_ITEM_BREAK.register()
    }

    @JvmField
    val ON_ITEM_USE = UnlockOnItemUseTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_ITEM_USE, Rebar)
        ON_ITEM_USE.register()
    }

    @JvmField
    val ON_ENTITY_KILL = UnlockOnEntityKillTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_ENTITY_KILL, Rebar)
        ON_ENTITY_KILL.register()
    }

    @JvmField
    val ON_BLOCK_PLACE = UnlockOnBlockPlaceTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_BLOCK_PLACE, Rebar)
        ON_BLOCK_PLACE.register()
    }

    @JvmField
    val ON_BLOCK_BREAK = UnlockOnBlockBreakTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_BLOCK_BREAK, Rebar)
        ON_BLOCK_BREAK.register()
    }

    @JvmField
    val ON_BLOCK_INTERACT = UnlockOnBlockInteractTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_BLOCK_INTERACT, Rebar)
        ON_BLOCK_INTERACT.register()
    }

    @JvmField
    val ON_RESEARCH = UnlockOnResearchTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_RESEARCH, Rebar)
        ON_RESEARCH.register()
    }

    @JvmField
    val ON_MULTIBLOCK_FORM = UnlockOnMultiblockFormTrigger

    init {
        Bukkit.getPluginManager().registerEvents(ON_MULTIBLOCK_FORM, Rebar)
        ON_MULTIBLOCK_FORM.register()
    }

    fun init() {

    }
}