package io.github.pylonmc.rebar.entity.interfaces

import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.entity.EntityListener
import io.github.pylonmc.rebar.entity.RebarEntity
import io.github.pylonmc.rebar.event.*
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.Keyed
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.jetbrains.annotations.ApiStatus
import java.util.*

/**
 * Represents an entity that 'ticks' (does something at a fixed time interval).
 */
interface TickingRebarEntity : Keyed {

    private val tickingData: TickingEntityData
        get() = tickingEntities.getOrPut(this) { TickingEntityData(
            RebarConfig.DEFAULT_TICK_INTERVAL,
            false,
        )}

    /**
     * The interval at which the [tick] function is called. You should generally use [setTickInterval]
     * in your place constructor instead of overriding this.
     */
    val tickInterval
        get() = tickingData.tickInterval

    /**
     * Whether the [tick] function should be called asynchronously. You should generally use
     * [setAsync] in your place constructor instead of overriding this.
     */
    val isAsync
        get() = tickingData.isAsync

    /**
     * Sets how often the [tick] function should be called (in Minecraft ticks)
     */
    fun setTickInterval(tickInterval: Int) {
        tickingData.tickInterval = tickInterval
    }

    /**
     * Calls [setTickInterval] with the integer value found in this block's configuration at the key `tick-interval`
     */
    fun setTickIntervalFromConfig() {
        setTickInterval(ConfigSection.fromSettings(key).getOrThrow("tick-interval", ConfigAdapter.INTEGER))
    }

    /**
     * Sets whether the [tick] function should be called asynchronously.
     *
     * WARNING: Setting an entity to tick asynchronously could have unintended consequences.
     *
     * Only set this option if you understand what 'asynchronous' means, and note that you
     * cannot interact with the world asynchronously.
     */
    fun setAsync(isAsync: Boolean) {
        tickingData.isAsync = isAsync
    }

    /**
     * The function that should be called periodically.
     */
    fun tick()

    @ApiStatus.Internal
    companion object : Listener {

        data class TickingEntityData(
            var tickInterval: Int,
            var isAsync: Boolean,
        )

        private val tickingEntityKey = rebarKey("ticking_entity_data", RebarSerializers.TICKING_ENTITY_DATA)

        private val tickingEntities = IdentityHashMap<TickingRebarEntity, TickingEntityData>()

        @EventHandler
        private fun onDeserialize(event: RebarEntityDeserializeEvent) {
            val entity = event.rebarEntity
            if (entity is TickingRebarEntity) {
                event.pdc.get(tickingEntityKey)?.let { tickingEntities[entity] = it }
            }
        }

        @EventHandler
        private fun onSerialize(event: RebarEntitySerializeEvent) {
            val entity = event.rebarEntity
            if (entity is TickingRebarEntity) {
                event.pdc.set(tickingEntityKey, tickingEntities[entity] ?: return)
            }
        }

        @EventHandler
        private fun onAdded(event: RebarEntityAddEvent) {
            val entity = event.rebarEntity
            if (entity is TickingRebarEntity) {
                startTicker(entity)
            }
        }

        @EventHandler
        private fun onUnload(event: RebarEntityUnloadEvent) {
            val entity = event.rebarEntity
            if (entity is TickingRebarEntity) {
                tickingEntities.remove(entity)
            }
        }

        @EventHandler
        private fun onRemove(event: RebarEntityRemoveEvent) {
            val entity = event.rebarEntity
            if (entity is TickingRebarEntity) {
                tickingEntities.remove(entity)
            }
        }

        /**
         * Returns true if the entity is still ticking, or false if the entity does
         * not exist, is not a ticking entity, or has errored and been unloaded.
         */
        @JvmStatic
        @ApiStatus.Internal
        fun isTicking(entity: RebarEntity<*>?): Boolean {
            return entity is TickingRebarEntity && tickingEntities[entity] != null
        }

        private fun startTicker(tickingEntity: TickingRebarEntity) {
            (tickingEntity as RebarEntity<*>).executor.repeatSync(tickingEntity.tickInterval.toLong()) {
                try {
                    tickingEntity.tick()
                } catch (e: Exception) {
                    EntityListener.logTickingErr(e, tickingEntity as RebarEntity<*>)
                }
            }
        }
    }
}