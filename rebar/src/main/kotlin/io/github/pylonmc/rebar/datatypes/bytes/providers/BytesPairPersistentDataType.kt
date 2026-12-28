package io.github.pylonmc.rebar.datatypes.bytes.providers

import io.github.pylonmc.rebar.util.getBytes
import io.github.pylonmc.rebar.util.putBytes
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

class BytesPairPersistentDataType<F : Any, S : Any>(
    val firstType: ByteBufferAdapter<F>,
    val secondType: ByteBufferAdapter<S>
) : BytesPersistentDataType<Pair<F, S>>() {
    @Suppress("UNCHECKED_CAST")
    override fun getComplexType(): Class<Pair<F, S>> = Pair::class.java as Class<Pair<F, S>>

    override fun toBuffer(complex: Pair<F, S>, context: PersistentDataAdapterContext): ByteBuffer {
        val firstBytes = firstType.toArray(complex.first, context)
        val secondBytes = secondType.toArray(complex.second, context)
        val capacity = Int.SIZE_BYTES + firstBytes.size + Int.SIZE_BYTES + secondBytes.size
        val buffer = ByteBuffer.allocate(capacity)
        buffer.putBytes(firstBytes)
        buffer.putBytes(secondBytes)
        return buffer
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Pair<F, S> {
        val first = firstType.fromArray(buffer.getBytes(), context)
        val second = secondType.fromArray(buffer.getBytes(), context)
        return first to second
    }

    companion object {
        fun <K : Any, V : Any> pairTypeFrom(
            firstType: ByteBufferAdapter<K>,
            secondType: ByteBufferAdapter<V>
        ): BytesPairPersistentDataType<K, V> = BytesPairPersistentDataType(firstType, secondType)
    }
}