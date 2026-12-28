package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.time.Duration

object BytesDurationPersistentDataType : BytesPersistentDataType<Duration>() {
    override fun getComplexType(): Class<Duration> = Duration::class.java

    override fun toBuffer(complex: Duration, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Long.SIZE_BYTES + Int.SIZE_BYTES)
        return buffer.putLong(complex.seconds)
            .putInt(complex.nano)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Duration {
        val seconds = buffer.getLong()
        val nanos = buffer.getInt()
        return Duration.ofSeconds(seconds, nanos.toLong())
    }
}