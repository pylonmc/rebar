package io.github.pylonmc.rebar.datatypes.bytes.providers

import io.github.pylonmc.rebar.util.getBytes
import io.github.pylonmc.rebar.util.putBytes
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import kotlin.jvm.java

class BytesSetPersistentDataType<T : Any>(
    val elementType: ByteBufferAdapter<T>
) : BytesPersistentDataType<Set<T>>() {
    @Suppress("UNCHECKED_CAST")
    override fun getComplexType(): Class<Set<T>> = Set::class.java as Class<Set<T>>

    override fun toBuffer(complex: Set<T>, context: PersistentDataAdapterContext): ByteBuffer {
        val elementBytes = complex.map { elementType.toArray(it, context) }
        val capacity = Int.SIZE_BYTES + elementBytes.sumOf { Int.SIZE_BYTES + it.size }
        val buffer = ByteBuffer.allocate(capacity)
        buffer.putInt(complex.size)
        for (bytes in elementBytes) {
            buffer.putBytes(bytes)
        }
        return buffer
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Set<T> {
        val set = mutableSetOf<T>()
        val size = buffer.getInt()
        for (i in 0 until size) {
            set.add(elementType.fromArray(buffer.getBytes(), context))
        }
        return set
    }

    companion object {
        fun <T : Any> setTypeFrom(
            elementType: ByteBufferAdapter<T>
        ): BytesSetPersistentDataType<T> = BytesSetPersistentDataType(elementType)
    }
}