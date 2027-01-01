package io.github.pylonmc.rebar.advancements.trigger.base

import io.github.pylonmc.rebar.advancements.trigger.AdvancementTrigger
import io.github.pylonmc.rebar.advancements.trigger.AdvancementTriggerInstance
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.Statistic

object UnlockOnPlayerStatisticTrigger :
    AdvancementTrigger<UnlockOnPlayerStatisticTrigger.Instance>(rebarKey("unlock_on_player_statistic")),
    Runnable {
    private var instancesByStatistic: Map<Statistic, List<Instance>>? = null

    override fun onInstancesChanged() {
        instancesByStatistic = null
    }

    private fun buildIndex(): Map<Statistic, List<Instance>> =
        instances.groupBy { it.statistic }

    override fun createTriggerInstance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        options: ConfigSection
    ): Instance {
        return Instance(
            advancementKey,
            criteriaKey,
            options.getOrThrow("statistic", ConfigAdapter.ENUM.from<Statistic>()),
            options.getOrThrow("value", ConfigAdapter.INTEGER)
        )
    }

    override fun run() {
        if (instancesByStatistic == null) {
            instancesByStatistic = buildIndex()
        }
        for ((statistic, triggerList) in instancesByStatistic!!) {
            for (player in Bukkit.getOnlinePlayers()) {
                val statisticValue = player.getStatistic(statistic)
                triggerList.filter { statisticValue >= it.value }.forEach {
                    it.trigger(player)
                }
            }
        }
    }

    class Instance(
        advancementKey: NamespacedKey,
        criteriaKey: String,
        val statistic: Statistic,
        val value: Int
    ) : AdvancementTriggerInstance(UnlockOnPlayerStatisticTrigger.key, advancementKey, criteriaKey)
}