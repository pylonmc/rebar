package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.recipe.ingredient.FluidWithAmount
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesFluidWithAmountPersistentDataType : BytesPersistentDataType<FluidWithAmount>() {
    override fun getComplexType() = FluidWithAmount::class.java

    override fun toBuffer(complex: FluidWithAmount, context: PersistentDataAdapterContext): ByteBuffer {
        val fluidBytes = RebarSerializers.B_REBAR_FLUID.toArray(complex.fluid, context)
        val buffer = ByteBuffer.allocate(
            fluidBytes.size
                    + Double.SIZE_BYTES
        )
        return buffer.put(fluidBytes)
            .putDouble(complex.amount)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): FluidWithAmount {
        val fluid = RebarSerializers.B_REBAR_FLUID.fromBuffer(buffer, context)
        val amount = buffer.getDouble()
        return FluidWithAmount(fluid, amount)
    }
}