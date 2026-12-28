package io.github.pylonmc.rebar.datatypes.bytes.providers

import io.github.pylonmc.rebar.util.getBytes
import io.github.pylonmc.rebar.util.putBytes
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

class BytesMapPersistentDataType<K : Any, V : Any>(
    val keyType: ByteBufferAdapter<K>,
    val valueType: ByteBufferAdapter<V>
) : BytesPersistentDataType<Map<K, V>>() {
    @Suppress("UNCHECKED_CAST")
    override fun getComplexType(): Class<Map<K, V>>  = Map::class.java as Class<Map<K, V>>

    override fun toBuffer(complex: Map<K, V>, context: PersistentDataAdapterContext): ByteBuffer {
        val keyBytes = complex.keys.map { keyType.toArray(it, context) }
        val valueBytes = complex.values.map { valueType.toArray(it, context) }
        val capacity = Int.SIZE_BYTES + keyBytes.sumOf { Int.SIZE_BYTES + it.size } + valueBytes.sumOf { Int.SIZE_BYTES + it.size }
        val buffer = ByteBuffer.allocate(capacity)
        buffer.putInt(complex.size)
        for (i in keyBytes.indices) {
            buffer.putBytes(keyBytes[i])
            buffer.putBytes(valueBytes[i])
        }
        return buffer
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Map<K, V> {
        val map = mutableMapOf<K, V>()
        val size = buffer.getInt()
        for (i in 0 until size) {
            val key = keyType.fromArray(buffer.getBytes(), context)
            val value = valueType.fromArray(buffer.getBytes(), context)
            map[key] = value
        }
        return map
    }

    companion object {
        fun <K : Any, V : Any> mapTypeFrom(
            keyType: ByteBufferAdapter<K>,
            valueType: ByteBufferAdapter<V>
        ): BytesMapPersistentDataType<K, V> = BytesMapPersistentDataType(keyType, valueType)
    }
}