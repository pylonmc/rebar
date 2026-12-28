package io.github.pylonmc.rebar.datatypes.bytes.providers

import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

interface ByteBufferAdapter<T : Any> {
    fun toBuffer(complex: T, context: PersistentDataAdapterContext): ByteBuffer
    fun toArray(complex: T, context: PersistentDataAdapterContext): ByteArray = toBuffer(complex, context).array()

    fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): T
    fun fromArray(array: ByteArray, context: PersistentDataAdapterContext): T = fromBuffer(ByteBuffer.wrap(array), context)
}