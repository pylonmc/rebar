package io.github.pylonmc.rebar.datatypes.bytes.providers

import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.nio.ByteBuffer

abstract class BytesPersistentDataType<T : Any> : PersistentDataType<ByteArray, T>, ByteBufferAdapter<T> {
    final override fun getPrimitiveType(): Class<ByteArray> = ByteArray::class.java
    abstract override fun getComplexType(): Class<T>

    abstract override fun toBuffer(complex: T, context: PersistentDataAdapterContext): ByteBuffer
    final override fun toPrimitive(complex: T, context: PersistentDataAdapterContext): ByteArray = toBuffer(complex, context).array()

    abstract override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): T
    final override fun fromPrimitive(primitive: ByteArray, context: PersistentDataAdapterContext): T = fromArray(primitive, context)
}