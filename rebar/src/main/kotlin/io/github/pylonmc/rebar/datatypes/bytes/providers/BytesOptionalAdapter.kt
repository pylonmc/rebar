package io.github.pylonmc.rebar.datatypes.bytes.providers

import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.getBytes
import io.github.pylonmc.rebar.util.putBoolean
import io.github.pylonmc.rebar.util.putBytes
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.Optional

class BytesOptionalAdapter<T : Any>(
    val adapter: ByteBufferAdapter<T>
) : ByteBufferAdapter<Optional<T>> {
    override fun toBuffer(complex: Optional<T>, context: PersistentDataAdapterContext): ByteBuffer {
        if (complex.isPresent) {
            val valueBytes = adapter.toArray(complex.get(), context)
            return ByteBuffer.allocate(Byte.SIZE_BYTES + Int.SIZE_BYTES + valueBytes.size)
                .putBoolean(true)
                .putBytes(valueBytes)
        } else {
            return ByteBuffer.allocate(Byte.SIZE_BYTES).putBoolean(false)
        }
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Optional<T> {
        val isPresent = buffer.getBoolean()
        return if (isPresent) {
            Optional.of(adapter.fromArray(buffer.getBytes(), context))
        } else {
            Optional.empty()
        }
    }

    companion object {
        fun <T : Any> optionalAdapterFrom(adapter: ByteBufferAdapter<T>): BytesOptionalAdapter<T> {
            return BytesOptionalAdapter(adapter)
        }
    }
}