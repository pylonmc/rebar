package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.event.RebarBlockDeserializeEvent
import io.github.pylonmc.rebar.event.RebarBlockSerializeEvent
import io.github.pylonmc.rebar.event.RebarBlockUnloadEvent
import io.github.pylonmc.rebar.fluid.FluidManager
import io.github.pylonmc.rebar.fluid.RebarFluid
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.jetbrains.annotations.ApiStatus
import java.util.*
import kotlin.math.max

/**
 * Allows for creating 'fluid buffers' in a block, which have a capacity
 * and can be filled and emptied by fluid connections.
 *
 * In more detail: Usually, fluid machines store fluids in internal 'buffers.'
 * For example, the press has an internal buffer used to store plant oil, of
 * size 1000mB by default. This is a common enough thing that we created this
 * interface to handle it. This interface allows your block to easily manage
 * fluid buffers.
 *
 * You will need to call [FluidBufferRebarBlock.createFluidBuffer]
 * when your block is placed and specify the buffer's fluid type, capacity,
 * whether it can take in fluids from input points, and whether it can supply
 * fluids to output points.
 *
 * You do not need to handle saving buffers or implement any of the
 * [FluidRebarBlock] methods for this; this is all done automatically.
 *
 * @see FluidTankRebarBlock
 * @see FluidRebarBlock
 */
interface FluidBufferRebarBlock : FluidRebarBlock {
    private val fluidBuffers: MutableMap<RebarFluid, FluidBufferData>
        get() = bufferFluidBlocks.getOrPut(this, ::mutableMapOf)

    private fun fluidData(fluid: RebarFluid) = fluidBuffers[fluid] ?: error("Block does not contain ${fluid.key}")

    /**
     * The fluids for which this block has a buffer
     */
    val buffers: Set<RebarFluid>
        @ApiStatus.NonExtendable
        get() = Collections.unmodifiableSet(fluidBuffers.keys)

    /**
     * Creates a fluid buffer with the specified fluid type and capacity
     *
     * @param input whether this buffer can be added to by fluid input points
     * @param output whether this buffer can be taken from by fluid output points
     */
    @ApiStatus.NonExtendable
    fun createFluidBuffer(fluid: RebarFluid, capacity: Double, input: Boolean, output: Boolean) {
        check(fluid !in fluidBuffers) { "Fluid $fluid already has a buffer" }
        fluidBuffers[fluid] = FluidBufferData(0.0, capacity, input, output)
    }

    /**
     * Deletes a fluid buffer
     */
    @ApiStatus.NonExtendable
    fun deleteFluidBuffer(fluid: RebarFluid) {
        fluidBuffers.remove(fluid)
    }

    /**
     * Returns whether a buffer exists for this fluid
     */
    @ApiStatus.NonExtendable
    fun hasFluid(fluid: RebarFluid): Boolean = fluid in fluidBuffers

    /**
     * Returns the amount of fluid stored in a buffer
     */
    @ApiStatus.NonExtendable
    fun fluidAmount(fluid: RebarFluid): Double = fluidData(fluid).amount

    /**
     * Returns the capacity of a buffer
     */
    fun fluidCapacity(fluid: RebarFluid): Double = fluidData(fluid).capacity

    /**
     * Returns the proportion of a buffer that has been filled
     */
    @ApiStatus.NonExtendable
    fun fluidProportion(fluid: RebarFluid): Double = fluidAmount(fluid) / fluidCapacity(fluid)

    /**
     * Returns the amount of space remaining in a fluid buffer
     */
    @ApiStatus.NonExtendable
    fun fluidSpaceRemaining(fluid: RebarFluid): Double = fluidCapacity(fluid) - fluidAmount(fluid)

    /**
     * Sets the new capacity of a buffer. Any existing fluid will not be
     * removed, so you may end up with a buffer containing more fluid
     * than it technically has capacity for.
     */
    @ApiStatus.NonExtendable
    fun setFluidCapacity(fluid: RebarFluid, capacity: Double) {
        check(capacity > -1.0e6)
        fluidData(fluid).capacity = max(0.0, capacity)
    }

    /**
     * Checks if a new amount of fluid is greater than zero and fits inside
     * the corresponding buffer.
     */
    @ApiStatus.NonExtendable
    fun canSetFluid(fluid: RebarFluid, amount: Double): Boolean =
        fluid in fluidBuffers && amount >= 0 && amount <= fluidData(fluid).capacity + FluidManager.EPSILON

    /**
     * Sets a fluid buffer only if the new amount of fluid is greater
     * than or equal to zero and fits in the buffer.
     *
     * @return true only if the buffer was set successfully
     */
    @ApiStatus.NonExtendable
    fun setFluid(fluid: RebarFluid, amount: Double): Boolean {
        if (canSetFluid(fluid, amount)) {
            fluidData(fluid).amount = max(0.0, amount)
            return true
        }
        return false
    }

    /**
     * Adds to a fluid buffer only if the new amount of fluid is greater
     * than or equal to zero and fits in the buffer.
     *
     * @return true only if the buffer was added to successfully
     */
    @ApiStatus.NonExtendable
    fun addFluid(fluid: RebarFluid, amount: Double): Boolean {
        return setFluid(fluid, fluidData(fluid).amount + amount)
    }

    /**
     * Adds to a fluid buffer only if the new amount of fluid is greater
     * than or equal to zero and fits in the buffer.
     *
     * @return true only if the buffer was added to successfully
     */
    @ApiStatus.NonExtendable
    fun addFluid(fluidWithAmount: FluidWithAmount): Boolean = addFluid(fluidWithAmount.fluid, fluidWithAmount.amount)

    /**
     * Removes from a fluid buffer only if the new amount of fluid is greater
     * than zero and fits in the buffer.
     *
     * @return true only if the buffer was removed from successfully
     */
    @ApiStatus.NonExtendable
    fun removeFluid(fluid: RebarFluid, amount: Double): Boolean {
        return setFluid(fluid, fluidData(fluid).amount - amount)
    }

    override fun fluidAmountRequested(fluid: RebarFluid): Double = if (hasFluid(fluid) && fluidData(fluid).input) fluidSpaceRemaining(fluid) else 0.0

    override fun getSuppliedFluids(): List<Pair<RebarFluid, Double>> = fluidBuffers.filter { it.value.output }.map { Pair(it.key, it.value.amount) }

    override fun onFluidAdded(fluid: RebarFluid, amount: Double) {
        addFluid(fluid, amount)
    }

    override fun onFluidRemoved(fluid: RebarFluid, amount: Double) {
        removeFluid(fluid, amount)
    }

    @ApiStatus.Internal
    companion object : Listener {

        internal data class FluidBufferData(
            var amount: Double,
            var capacity: Double,
            var input: Boolean,
            var output: Boolean,
        )

        private val fluidBuffersKey = rebarKey(
            "buffer_fluid_block_fluid_buffers",
            RebarSerializers.MAP.mapTypeFrom(RebarSerializers.REBAR_FLUID, RebarSerializers.FLUID_BUFFER_DATA)
        )

        private val bufferFluidBlocks = IdentityHashMap<FluidBufferRebarBlock, MutableMap<RebarFluid, FluidBufferData>>()

        @EventHandler
        private fun onDeserialize(event: RebarBlockDeserializeEvent) {
            val block = event.rebarBlock
            if (block is FluidBufferRebarBlock) {
                event.pdc.get(fluidBuffersKey)?.toMutableMap()?.let { bufferFluidBlocks[block] = it }
            }
        }

        @EventHandler
        private fun onSerialize(event: RebarBlockSerializeEvent) {
            val block = event.rebarBlock
            if (block is FluidBufferRebarBlock) {
                event.pdc.set(fluidBuffersKey, bufferFluidBlocks[block] ?: return)
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onUnload(event: RebarBlockUnloadEvent) {
            val block = event.rebarBlock
            if (block is FluidBufferRebarBlock) {
                bufferFluidBlocks.remove(block)
            }
        }
    }
}