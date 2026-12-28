package io.github.pylonmc.rebar.datatypes.vanilla.providers

import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType

/**
 * A [PersistentDataType] that first converts the complex type
 * to another type, which then uses the delegate to convert to the primitive type.
 *
 * @param P the primitive type
 * @param D the delegated type
 * @param C the complex type
 */
abstract class DelegatePersistentDataType<P : Any, D : Any, C : Any>(
    val delegate: PersistentDataType<P, D>
) : PersistentDataType<P, C> {
    override fun getPrimitiveType(): Class<P> = delegate.primitiveType
    abstract override fun getComplexType(): Class<C>

    abstract fun toDelegate(complex: C, context: PersistentDataAdapterContext): D
    override fun toPrimitive(complex: C, context: PersistentDataAdapterContext): P {
        return delegate.toPrimitive(toDelegate(complex, context), context)
    }

    abstract fun fromDelegate(delegate: D, context: PersistentDataAdapterContext): C
    override fun fromPrimitive(primitive: P, context: PersistentDataAdapterContext): C {
        return fromDelegate(delegate.fromPrimitive(primitive, context), context)
    }

    companion object {

    }
}