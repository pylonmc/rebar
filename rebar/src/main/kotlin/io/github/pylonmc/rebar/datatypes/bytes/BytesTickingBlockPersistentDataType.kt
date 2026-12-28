package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.putBoolean
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesTickingBlockPersistentDataType : BytesPersistentDataType<TickingRebarBlock.Companion.TickingBlockData>() {
    override fun getComplexType(): Class<TickingRebarBlock.Companion.TickingBlockData> = TickingRebarBlock.Companion.TickingBlockData::class.java

    override fun toBuffer(complex: TickingRebarBlock.Companion.TickingBlockData, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Int.SIZE_BYTES + Byte.SIZE_BYTES)
        return buffer.putInt(complex.tickInterval)
            .putBoolean(complex.isAsync)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): TickingRebarBlock.Companion.TickingBlockData {
        val tickInterval = buffer.getInt()
        val isAsync = buffer.getBoolean()
        return TickingRebarBlock.Companion.TickingBlockData(tickInterval, isAsync, null)
    }
}