package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.block.interfaces.FluidBufferRebarBlock
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.putBoolean
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesFluidBufferDataPersistentDataType : BytesPersistentDataType<FluidBufferRebarBlock.Companion.FluidBufferData>() {
    override fun getComplexType(): Class<FluidBufferRebarBlock.Companion.FluidBufferData> = FluidBufferRebarBlock.Companion.FluidBufferData::class.java

    override fun toBuffer(
        complex: FluidBufferRebarBlock.Companion.FluidBufferData,
        context: PersistentDataAdapterContext
    ): ByteBuffer {
        val buffer = ByteBuffer.allocate(Double.SIZE_BYTES * 2 + Byte.SIZE_BYTES * 2)
        return buffer.putDouble(complex.amount)
            .putDouble(complex.capacity)
            .putBoolean(complex.input)
            .putBoolean(complex.output)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): FluidBufferRebarBlock.Companion.FluidBufferData {
        val amount = buffer.getDouble()
        val capacity = buffer.getDouble()
        val input = buffer.getBoolean()
        val output = buffer.getBoolean()
        return FluidBufferRebarBlock.Companion.FluidBufferData(amount, capacity, input, output)
    }
}