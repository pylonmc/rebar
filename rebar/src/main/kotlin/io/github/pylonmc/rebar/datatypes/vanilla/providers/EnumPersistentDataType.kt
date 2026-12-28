package io.github.pylonmc.rebar.datatypes.vanilla.providers

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.lang.Enum.valueOf

/**
 * A [PersistentDataType] that can be used with any enum class (such as [org.bukkit.Material]).
 *
 * Assumes that the enum names do not change between serialization and deserialization. (For
 * example, if you serialize `Sound.EPIC_SOUND` and later rename it to `Sound.GREAT_SOUND`, this
 * will obviously fail to deserialize as `Sound.EPIC_SOUND` no longer exists).
 */
class EnumPersistentDataType<E : Enum<E>>(
    val enumClass: Class<E>
) : DelegatePersistentDataType<String, String, E>(RebarSerializers.STRING) {
    override fun getComplexType(): Class<E> = enumClass
    override fun toDelegate(complex: E, context: PersistentDataAdapterContext): String = complex.name
    override fun fromDelegate(delegate: String, context: PersistentDataAdapterContext): E = valueOf(enumClass, delegate)

    companion object {
        fun <E : Enum<E>> enumTypeFrom(enumClass: Class<E>): EnumPersistentDataType<E> {
            return EnumPersistentDataType(enumClass)
        }

        inline fun <reified E : Enum<E>> enumTypeFrom(): EnumPersistentDataType<E> {
            return EnumPersistentDataType(E::class.java)
        }
    }
}