package io.github.pylonmc.rebar.datatypes.bytes.providers

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import java.lang.Enum.valueOf

class BytesEnumPersistentDataType<E : Enum<E>>(
    val enumClass: Class<E>
) : BytesDelegatePersistentDataType<String, E>(RebarSerializers.B_STRING) {
    override fun getComplexType(): Class<E> = enumClass

    override fun toDelegate(complex: E): String = complex.name

    override fun fromDelegate(delegate: String): E = valueOf(enumClass, delegate)

    companion object {
        fun <E : Enum<E>> enumTypeFrom(enumClass: Class<E>): BytesEnumPersistentDataType<E> {
            return BytesEnumPersistentDataType(enumClass)
        }

        inline fun <reified E : Enum<E>> enumTypeFrom(): BytesEnumPersistentDataType<E> {
            return BytesEnumPersistentDataType(E::class.java)
        }
    }
}