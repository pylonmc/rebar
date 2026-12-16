package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.async.ChunkScope
import io.github.pylonmc.rebar.block.BlockListener
import io.github.pylonmc.rebar.block.BlockListener.logEventHandleErr
import io.github.pylonmc.rebar.block.RebarBlock
import io.github.pylonmc.rebar.block.RebarBlockSchema
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.event.*
import io.github.pylonmc.rebar.util.createChildContext
import io.github.pylonmc.rebar.util.delayTicks
import io.github.pylonmc.rebar.util.position.position
import io.github.pylonmc.rebar.util.rebarKey
import kotlinx.coroutines.*
import org.bukkit.Keyed
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.jetbrains.annotations.ApiStatus
import java.util.*

/**
 * Represents a block that 'ticks' (does something at a fixed time interval).
 *
 * To use this interface, override [TickingRebarBlock.tick] with your desired ticking
 * logic and optionally call [TickingRebarBlock.setTickInterval] in your place
 * constructor. If [TickingRebarBlock.setTickInterval] is not called, the tick interval
 * defaults to [RebarConfig.DEFAULT_TICK_INTERVAL].
 *
 * You can make the block tick asynchronously by calling [setAsync]. You should only do
 * this if you know what you are doing and understand the
 * [implications of doing something asynchronously](https://docs.papermc.io/paper/dev/scheduler/#difference-between-synchronous-and-asynchronous-tasks).
 *
 * If your [TickingRebarBlock.tick] function errors (or certain
 * implemented methods for other interfaces error) more than [RebarConfig.ALLOWED_BLOCK_ERRORS] times,
 * the block will be turned into a phantom block.
 */
interface TickingRebarBlock : Keyed {

    private val tickingData: TickingBlockData
        get() = tickingBlocks.getOrPut(this) {
            TickingBlockData(
                RebarConfig.DEFAULT_TICK_INTERVAL,
                false,
                null
            )
        }

    /**
     * The interval at which the [tick] function is called. You should generally use [setTickInterval]
     * in your place constructor instead of overriding this.
     */
    val tickInterval: Int
        get() = tickingData.tickInterval

    /**
     * How many times the block ticks per second
     */
    @get:ApiStatus.NonExtendable
    val ticksPerSecond: Double
        get() = 20.0 / tickInterval

    /**
     * Whether the [tick] function should be called asynchronously. You should generally use
     * [setAsync] in your place constructor instead of overriding this.
     */
    val isAsync: Boolean
        get() = tickingData.isAsync

    /**
     * Sets how often the [tick] function should be called (in Minecraft ticks).
     *
     * This is assumed to be constant for all instances of a block. Should you have a use case where you need to have
     * different blocks have different tick intervals, please make an issue on the GitHub repository and explain your use case.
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
     * This is assumed to be constant for all instances of a block. Should you have a use case where you need to have
     * different blocks be async, please make an issue on the GitHub repository and explain your use case.
     *
     * WARNING: Settings a block to tick asynchronously could have unintended consequences.
     *
     * Only set this option if you understand the
     * [implications of doing something asynchronously](https://docs.papermc.io/paper/dev/scheduler/#difference-between-synchronous-and-asynchronous-tasks).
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

        internal data class TickingBlockData(
            var tickInterval: Int,
            var isAsync: Boolean,
            var job: Job?,
        )

        private val tickingBlockKey = rebarKey("ticking_block_data", RebarSerializers.TICKING_BLOCK_DATA)

        private val tickingBlocks = IdentityHashMap<TickingRebarBlock, TickingBlockData>()

        @EventHandler
        private fun onDeserialize(event: RebarBlockDeserializeEvent) {
            val block = event.rebarBlock
            if (block is TickingRebarBlock) {
                event.pdc.get(tickingBlockKey)?.let { tickingBlocks[block] = it }
            }
        }

        @EventHandler
        private fun onSerialize(event: RebarBlockSerializeEvent) {
            val block = event.rebarBlock
            if (block is TickingRebarBlock) {
                event.pdc.set(tickingBlockKey, tickingBlocks[block] ?: return)
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onUnload(event: RebarBlockUnloadEvent) {
            val block = event.rebarBlock
            if (block is TickingRebarBlock) {
                tickingBlocks.remove(block)?.job?.cancel()
            }
        }

        @EventHandler
        private fun onBreak(event: RebarBlockBreakEvent) {
            val block = event.rebarBlock
            if (block is TickingRebarBlock) {
                tickingBlocks.remove(block)?.job?.cancel()
            }
        }

        @EventHandler
        private fun onRebarBlockPlace(event: RebarBlockPlaceEvent) {
            val block = event.rebarBlock
            if (block is TickingRebarBlock) {
                startTicker(block)
            }
        }

        @EventHandler
        private fun onRebarBlockLoad(event: RebarBlockLoadEvent) {
            val block = event.rebarBlock
            if (block is TickingRebarBlock) {
                startTicker(block)
            }
        }

        /**
         * Returns true if the block is still ticking, or false if the block does
         * not exist, is not a ticking block, or has errored and been unloaded.
         */
        @JvmStatic
        @ApiStatus.Internal
        fun isTicking(block: RebarBlock?): Boolean {
            return block is TickingRebarBlock && tickingBlocks[block]?.job?.isActive == true
        }

        @JvmSynthetic
        internal fun stopTicking(block: TickingRebarBlock) {
            tickingBlocks[block]?.job?.cancel()
        }

        private val dispatchers = mutableMapOf<RebarBlockSchema, CoroutineDispatcher>()

        private fun startTicker(tickingBlock: TickingRebarBlock) {
            if (tickingBlock.tickingData.job != null) {
                tickingBlock.tickingData.job!!.cancel()
            }

            val rebarBlock = tickingBlock as RebarBlock
            val dispatcher = dispatchers.getOrPut(rebarBlock.schema) {
                if (tickingBlock.isAsync) Dispatchers.Default
                else Rebar.mainThreadDispatcher
            }
            val scope = ChunkScope(Rebar.scope.coroutineContext.createChildContext(), rebarBlock.block.chunk.position)
            tickingBlock.tickingData.job = scope.launch(dispatcher) {
                while (true) {
                    delayTicks(tickingBlock.tickInterval.toLong())
                    try {
                        tickingBlock.tick()
                    } catch (e: Exception) {
                        if (e is CancellationException) {
                            throw e
                        }
                        withContext(Rebar.mainThreadDispatcher) {
                            BlockListener.logEventHandleErr(null, e, tickingBlock as RebarBlock)
                        }
                    }
                }
            }
        }
    }
}