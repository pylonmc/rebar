package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesDelegatePersistentDataType
import org.bukkit.NamespacedKey

object BytesNamespacedKeyPersistentDataType : BytesDelegatePersistentDataType<String, NamespacedKey>(RebarSerializers.B_STRING) {
    override fun getComplexType(): Class<NamespacedKey> = NamespacedKey::class.java
    override fun toDelegate(complex: NamespacedKey): String = complex.toString()
    override fun fromDelegate(delegate: String): NamespacedKey = NamespacedKey.fromString(delegate)!!
}