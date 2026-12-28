package io.github.pylonmc.rebar.datatypes.bytes.providers

import io.github.pylonmc.rebar.util.getBytes
import io.github.pylonmc.rebar.util.putBytes
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import kotlin.jvm.java

class BytesListPersistentDataType<T : Any>(
    val elementType: ByteBufferAdapter<T>
) : BytesPersistentDataType<List<T>>() {
    @Suppress("UNCHECKED_CAST")
    override fun getComplexType(): Class<List<T>> = List::class.java as Class<List<T>>

    override fun toBuffer(complex: List<T>, context: PersistentDataAdapterContext): ByteBuffer {
        val elementBytes = complex.map { elementType.toArray(it, context) }
        val capacity = Int.SIZE_BYTES + elementBytes.sumOf { Int.SIZE_BYTES + it.size }
        val buffer = ByteBuffer.allocate(capacity)
        buffer.putInt(complex.size)
        for (bytes in elementBytes) {
            buffer.putBytes(bytes)
        }
        return buffer
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): List<T> {
        val list = mutableListOf<T>()
        val size = buffer.getInt()
        for (i in 0 until size) {
            list.add(elementType.fromArray(buffer.getBytes(), context))
        }
        return list
    }

    companion object {
        fun <T : Any> listTypeFrom(
            elementType: ByteBufferAdapter<T>
        ): BytesListPersistentDataType<T> = BytesListPersistentDataType(elementType)
    }
}