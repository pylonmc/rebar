package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.event.RebarBlockDeserializeEvent
import io.github.pylonmc.rebar.event.RebarBlockSerializeEvent
import io.github.pylonmc.rebar.event.RebarBlockUnloadEvent
import io.github.pylonmc.rebar.fluid.RebarFluid
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount
import io.github.pylonmc.rebar.util.FLUID_EPSILON
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.jetbrains.annotations.ApiStatus
import java.util.*
import kotlin.math.max

/**
 * A common pattern is a 'fluid tank' which can only store one fluid at a
 * time, but can store many types of fluids. `RebarFluidTank` implements this
 * pattern.
 *
 * To use this interface, call [FluidTankRebarBlock.setCapacity] in your place
 * constructor and implement [isAllowedFluid] to control which fluids can be
 * stored in this tank.
 *
 * As with [FluidBufferRebarBlock], you do not need to handle saving buffers
 * or implement any of the [FluidRebarBlock] methods for this; this is all
 * done automatically.
 *
 * @see FluidBufferRebarBlock
 * @see FluidRebarBlock
 */
interface FluidTankRebarBlock : FluidRebarBlock {

    private val fluidData: FluidTankData
        get() = fluidTankBlocks.getOrPut(this) { FluidTankData(
            null,
            0.0,
            0.0,
            input = false,
            output = false
        )}

    /**
     * The type of fluid stored in the tank
     */
    val fluidType: RebarFluid?
        get() = fluidData.fluid

    /**
     * The capacity of the tank
     */
    val fluidCapacity: Double
            get() = fluidData.capacity

    /**
     * The amount of fluid stored in the tank
     */
    val fluidAmount: Double
            get() = fluidData.amount

    /**
     * The fluid type and amount, as a [FluidWithAmount]
     */
    val fluidWithAmount: FluidWithAmount?
        get() = fluidType?.let { FluidWithAmount(it, fluidAmount) }

    /**
     * Ignoring fluid types and amounts, returns true if the tank can currently have fluid piped into it
     */
    fun canInput() = true

    /**
     * Ignoring fluid types and amounts, returns true if the tank can currently have fluid piped out of it
     */
    fun canOutput() = true

    /**
     * The amount of space remaining in the tank
     */
    val fluidSpaceRemaining: Double
            get() = fluidData.capacity - fluidData.amount

    fun isAllowedFluid(fluid: RebarFluid): Boolean

    /**
     * Sets the type of fluid in the fluid tank.
     */
    fun setFluidType(fluid: RebarFluid?) {
        fluidData.fluid = fluid
    }

    /**
     * Sets the capacity of the fluid tank
     */
    fun setCapacity(capacity: Double) {
        check(capacity > -FLUID_EPSILON)
        fluidData.capacity = max(0.0, capacity)
    }

    /**
     * Checks if a new amount of fluid is greater than zero and fits inside
     * the tank.
     */
    fun canSetFluid(amount: Double): Boolean
            = amount > -FLUID_EPSILON && amount < fluidData.capacity + FLUID_EPSILON

    /**
     * Checks if adding a certain amount of fluid would result in a valid
     * fluid amount.
     */
    fun canAddFluid(amount: Double)
            = canSetFluid(fluidData.amount + amount)

    /**
     * Checks if adding a certain amount of fluid of a certain type would
     * result in a valid fluid amount.
     */
    fun canAddFluid(fluid: RebarFluid?, amount: Double)
            = (fluid == null || fluidData.fluid == null || fluid == fluidData.fluid) && (fluid == null || isAllowedFluid(fluid)) && canSetFluid(fluidData.amount + amount)

    /**
     * Checks if adding a certain amount of fluid of a certain type would
     * result in a valid fluid amount.
     */
    fun canAddFluid(fluidWithAmount: FluidWithAmount) = canAddFluid(fluidWithAmount.fluid, fluidWithAmount.amount)

    /**
     * Sets the fluid amount only if the new amount of fluid is greater
     * than zero and fits in the tank.
     *
     * @return true only if the fluid amount was set successfully
     */
    fun setFluid(amount: Double): Boolean {
        if (canSetFluid(amount)) {
            val original = fluidData.amount
            fluidData.amount = max(0.0, amount)

            if (original > amount && amount < FLUID_EPSILON) {
                setFluidType(null)
                setFluid(0.0)
            }
            return true
        }
        return false
    }

    /**
     * Sets the fluid amount only if the new amount of fluid is greater
     * than zero and fits in the tank. Also sets the fluid type to the
     * specified type.
     *
     * @return true only if the fluid amount was set successfully
     */
    fun setFluid(fluid: RebarFluid, amount: Double): Boolean {
        setFluidType(fluid)
        return setFluid(amount)
    }

    /**
     * Adds to the tank only if the new amount of fluid is greater
     * than zero and fits in the tank.
     *
     * @return true only if the tank was added to successfully
     */
    fun addFluid(amount: Double): Boolean
            = setFluid(fluidAmount + amount)

    /**
     * Adds to the tank only if the new amount of fluid is greater
     * than zero and fits in the tank. Also sets the fluid type to
     * the specified type.
     *
     * @return true only if the tank was added to successfully
     */
    fun addFluid(fluid: RebarFluid, amount: Double): Boolean {
        setFluidType(fluid)
        return addFluid(amount)
    }

    /**
     * Adds to the tank only if the new amount of fluid is greater
     * than zero and fits in the tank. Also sets the fluid type to
     * the specified type.
     *
     * @return true only if the tank was added to successfully
     */
    fun addFluid(fluidWithAmount: FluidWithAmount): Boolean = addFluid(fluidWithAmount.fluid, fluidWithAmount.amount)

    /**
     * Removes from the tank only if the new amount of fluid is greater
     * than zero and fits in the tank.
     *
     * @return true only if the tank was added to successfully
     */
    fun removeFluid(amount: Double): Boolean
            = setFluid(fluidAmount - amount)

    override fun fluidAmountRequested(fluid: RebarFluid): Double {
        if (!canInput() || !isAllowedFluid(fluid)) {
            return 0.0
        }

        val fluidData = this.fluidData // local variable to save calling fluidData getter multiple times
        return if (fluidData.fluid == null) {
            fluidData.capacity
        } else if (fluid == fluidData.fluid && fluidData.amount <= fluidData.capacity - FLUID_EPSILON) {
            fluidData.capacity - fluidData.amount
        } else {
            0.0
        }
    }

    override fun getSuppliedFluids(): List<Pair<RebarFluid, Double>> {
        if (!canOutput()) return emptyList()
        val fluidData = this.fluidData // local variable to save calling fluidData getter multiple times
        return if (fluidData.fluid == null) {
            emptyList()
        } else {
            listOf(Pair(fluidData.fluid!!, fluidData.amount))
        }
    }

    override fun onFluidAdded(fluid: RebarFluid, amount: Double) {
        if (fluid != fluidType) {
            setFluidType(fluid)
        }
        addFluid(amount)
    }

    override fun onFluidRemoved(fluid: RebarFluid, amount: Double) {
        check(fluid == fluidType)
        removeFluid(amount)
    }

    @ApiStatus.Internal
    companion object : Listener {

        internal data class FluidTankData(
            var fluid: RebarFluid?,
            var amount: Double,
            var capacity: Double,
            var input: Boolean,
            var output: Boolean,
        )

        private val fluidTankKey = rebarKey("fluid_tank_data", RebarSerializers.FLUID_TANK_DATA)

        private val fluidTankBlocks = IdentityHashMap<FluidTankRebarBlock, FluidTankData>()

        @EventHandler
        private fun onDeserialize(event: RebarBlockDeserializeEvent) {
            val block = event.rebarBlock
            if (block is FluidTankRebarBlock) {
                event.pdc.get(fluidTankKey)?.let { fluidTankBlocks[block] = it }
            }
        }

        @EventHandler
        private fun onSerialize(event: RebarBlockSerializeEvent) {
            val block = event.rebarBlock
            if (block is FluidTankRebarBlock) {
                event.pdc.set(fluidTankKey, fluidTankBlocks[block] ?: return)
            }
        }

        @EventHandler(priority = EventPriority.MONITOR)
        private fun onUnload(event: RebarBlockUnloadEvent) {
            val block = event.rebarBlock
            if (block is FluidTankRebarBlock) {
                fluidTankBlocks.remove(block)
            }
        }
    }
}