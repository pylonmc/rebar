package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesOptionalAdapter
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.putBoolean
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.*

object BytesFluidTankDataPersistentDataType : BytesPersistentDataType<FluidTankRebarBlock.Companion.FluidTankData>() {
    val fluidType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_REBAR_FLUID)

    override fun getComplexType(): Class<FluidTankRebarBlock.Companion.FluidTankData> = FluidTankRebarBlock.Companion.FluidTankData::class.java

    override fun toBuffer(complex: FluidTankRebarBlock.Companion.FluidTankData, context: PersistentDataAdapterContext): ByteBuffer {
        val fluidBytes = fluidType.toArray(Optional.ofNullable(complex.fluid), context)
        val buffer = ByteBuffer.allocate(
            fluidBytes.size
                    + Double.SIZE_BYTES * 2
                    + Byte.SIZE_BYTES * 2
        )
        return buffer.put(fluidBytes)
            .putDouble(complex.amount)
            .putDouble(complex.capacity)
            .putBoolean(complex.input)
            .putBoolean(complex.output)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): FluidTankRebarBlock.Companion.FluidTankData {
        val fluid = fluidType.fromBuffer(buffer, context).orElse(null)
        val amount = buffer.getDouble()
        val capacity = buffer.getDouble()
        val input = buffer.getBoolean()
        val output = buffer.getBoolean()
        return FluidTankRebarBlock.Companion.FluidTankData(fluid, amount, capacity, input, output)
    }
}