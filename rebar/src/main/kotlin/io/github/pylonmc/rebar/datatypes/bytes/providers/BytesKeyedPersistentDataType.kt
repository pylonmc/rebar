package io.github.pylonmc.rebar.datatypes.bytes.providers

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.registry.RebarRegistry
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.Registry

/**
 * A [org.bukkit.persistence.PersistentDataType] that can be used with any class that implements [Keyed].
 */
abstract class BytesKeyedPersistentDataType<T : Keyed>(
    val type: Class<T>
) : BytesDelegatePersistentDataType<NamespacedKey, T>(RebarSerializers.B_NAMESPACED_KEY) {
    override fun getComplexType(): Class<T> = type
    override fun toDelegate(complex: T): NamespacedKey = complex.key
    override fun fromDelegate(delegate: NamespacedKey): T = retrieve(delegate)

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
        ): BytesKeyedPersistentDataType<T> {
            return object : BytesKeyedPersistentDataType<T>(type) {
                override fun retrieve(key: NamespacedKey): T = retrievalFunction(key)
            }
        }

        @JvmSynthetic
        inline fun <reified T : Keyed> keyedTypeFrom(
            crossinline retrievalFunction: (NamespacedKey) -> T
        ): BytesKeyedPersistentDataType<T> {
            return object : BytesKeyedPersistentDataType<T>(T::class.java) {
                override fun retrieve(key: NamespacedKey): T = retrievalFunction(key)
            }
        }

        @JvmStatic
        fun <T : Keyed> fromRegistry(type: Class<T>, registry: Registry<T>): BytesKeyedPersistentDataType<T> = object : BytesKeyedPersistentDataType<T>(type) {
            override fun retrieve(key: NamespacedKey): T = registry.getOrThrow(key)
        }

        @JvmSynthetic
        inline fun <reified T : Keyed> fromRegistry(registry: Registry<T>) = fromRegistry(T::class.java, registry)

        @JvmStatic
        fun <T : Keyed> fromRegistry(type: Class<T>, registry: RebarRegistry<T>): BytesKeyedPersistentDataType<T> = object : BytesKeyedPersistentDataType<T>(type) {
            override fun retrieve(key: NamespacedKey): T = registry.getOrThrow(key)
        }

        @JvmSynthetic
        inline fun <reified T : Keyed> fromRegistry(registry: RebarRegistry<T>) = fromRegistry(T::class.java, registry)
    }
}