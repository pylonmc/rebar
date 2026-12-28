package io.github.pylonmc.rebar.datatypes.bytes.providers

import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

abstract class BytesDelegatePersistentDataType<D: Any, T : Any>(
    val delegateType: ByteBufferAdapter<D>,
) : BytesPersistentDataType<T>() {
    abstract override fun getComplexType(): Class<T>

    abstract fun toDelegate(complex: T): D
    final override fun toBuffer(complex: T, context: PersistentDataAdapterContext): ByteBuffer = delegateType.toBuffer(toDelegate(complex), context)

    abstract fun fromDelegate(delegate: D): T
    final override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): T = fromDelegate(delegateType.fromBuffer(buffer, context))

    companion object {

    }
}