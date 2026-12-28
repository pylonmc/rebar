package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesDelegatePersistentDataType
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer


object BytesComponentPersistentDataType : BytesDelegatePersistentDataType<String, Component>(RebarSerializers.B_STRING) {
    private val serializer = GsonComponentSerializer.gson()
    override fun getComplexType(): Class<Component> = Component::class.java
    override fun toDelegate(complex: Component): String = serializer.serialize(complex)
    override fun fromDelegate(delegate: String): Component = serializer.deserialize(delegate)
}