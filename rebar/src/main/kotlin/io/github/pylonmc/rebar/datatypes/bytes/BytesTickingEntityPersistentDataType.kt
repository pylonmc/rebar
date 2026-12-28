package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.entity.interfaces.TickingRebarEntity
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.putBoolean
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesTickingEntityPersistentDataType : BytesPersistentDataType<TickingRebarEntity.Companion.TickingEntityData>() {
    override fun getComplexType(): Class<TickingRebarEntity.Companion.TickingEntityData> = TickingRebarEntity.Companion.TickingEntityData::class.java

    override fun toBuffer(
        complex: TickingRebarEntity.Companion.TickingEntityData,
        context: PersistentDataAdapterContext
    ): ByteBuffer {
        val buffer = ByteBuffer.allocate(Int.SIZE_BYTES + Byte.SIZE_BYTES)
        return buffer.putInt(complex.tickInterval)
            .putBoolean(complex.isAsync)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): TickingRebarEntity.Companion.TickingEntityData {
        val tickInterval = buffer.getInt()
        val isAsync = buffer.getBoolean()
        return TickingRebarEntity.Companion.TickingEntityData(tickInterval, isAsync, null)
    }
}