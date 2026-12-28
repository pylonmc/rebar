package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesDelegatePersistentDataType
import org.bukkit.Bukkit
import org.bukkit.World
import java.util.UUID

object BytesWorldPersistentDataType : BytesDelegatePersistentDataType<UUID, World>(RebarSerializers.B_UUID) {
    override fun getComplexType(): Class<World> = World::class.java
    override fun toDelegate(complex: World): UUID = complex.uid
    override fun fromDelegate(delegate: UUID): World = Bukkit.getWorld(delegate) ?: throw IllegalArgumentException(delegate.toString())
}