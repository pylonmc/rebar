package io.github.pylonmc.rebar.datatypes.vanilla

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.registry.RebarRegistry
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType

/**
 * A [PersistentDataType] that can be used with any class that implements [Keyed].
 */
abstract class KeyedPersistentDataType<T : Keyed>(val type: Class<T>) : PersistentDataType<String, T> {

    override fun getPrimitiveType(): Class<String> = String::class.java

    override fun getComplexType(): Class<T> = type

    override fun toPrimitive(complex: T, context: PersistentDataAdapterContext): String {
        return RebarSerializers.NAMESPACED_KEY.toPrimitive(complex.key, context)
    }

    override fun fromPrimitive(
        primitive: String,
        context: PersistentDataAdapterContext
    ): T {
        val key = RebarSerializers.NAMESPACED_KEY.fromPrimitive(primitive, context)
        return retrieve(key)
    }

    /**
     * Gets the value of the keyed type corresponding to [T].
     *
     * For example, if you are using this for [io.github.pylonmc.rebar.item.research.Research]es,
     * you would want to do `RebarRegistry.RESEARCHES.getOrThrow(key)`.
     */
    abstract fun retrieve(key: NamespacedKey): T

    companion object {
        @JvmStatic
        fun <T : Keyed> keyedTypeFrom(
            type: Class<T>,
            retrievalFunction: (NamespacedKey) -> T
        ): PersistentDataType<String, T> {
            return object : KeyedPersistentDataType<T>(type) {
                override fun retrieve(key: NamespacedKey): T = retrievalFunction(key)
            }
        }

        @JvmSynthetic
        inline fun <reified T : Keyed> keyedTypeFrom(
            crossinline retrievalFunction: (NamespacedKey) -> T
        ): PersistentDataType<String, T> {
            return object : KeyedPersistentDataType<T>(T::class.java) {
                override fun retrieve(key: NamespacedKey): T = retrievalFunction(key)
            }
        }

        @JvmStatic
        fun <T : Keyed> fromRegistry(type: Class<T>, registry: Registry<T>): PersistentDataType<String, T> = object : KeyedPersistentDataType<T>(type) {
            override fun retrieve(key: NamespacedKey): T = registry.getOrThrow(key)
        }

        @JvmSynthetic
        inline fun <reified T : Keyed> fromRegistry(registry: Registry<T>) = fromRegistry(T::class.java, registry)

        @JvmStatic
        fun <T : Keyed> fromRegistry(type: Class<T>, registry: RebarRegistry<T>): PersistentDataType<String, T> = object : KeyedPersistentDataType<T>(type) {
            override fun retrieve(key: NamespacedKey): T = registry.getOrThrow(key)
        }

        @JvmSynthetic
        inline fun <reified T : Keyed> fromRegistry(registry: RebarRegistry<T>) = fromRegistry(T::class.java, registry)
    }
}