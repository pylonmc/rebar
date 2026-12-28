package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.UUID

object BytesUUIDPersistentDataType : BytesPersistentDataType<UUID>() {
    override fun getComplexType(): Class<UUID> = UUID::class.java

    override fun toBuffer(complex: UUID, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Long.SIZE_BYTES * 2)
        return buffer.putLong(complex.mostSignificantBits)
            .putLong(complex.leastSignificantBits)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): UUID {
        val mostSigBits = buffer.getLong()
        val leastSigBits = buffer.getLong()
        return UUID(mostSigBits, leastSigBits)
    }
}