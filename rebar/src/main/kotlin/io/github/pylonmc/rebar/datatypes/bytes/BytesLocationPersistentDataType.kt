package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesOptionalAdapter
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.*

object BytesLocationPersistentDataType : BytesPersistentDataType<Location>() {
    private val worldType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_UUID)

    override fun getComplexType(): Class<Location> = Location::class.java

    override fun toBuffer(complex: Location, context: PersistentDataAdapterContext): ByteBuffer {
        val worldBytes = worldType.toArray(Optional.ofNullable(complex.world?.uid), context)
        val buffer = ByteBuffer.allocate(
            worldBytes.size
                    + Double.SIZE_BYTES * 3
                    + Float.SIZE_BYTES * 2
        )
        return buffer.put(worldBytes)
            .putDouble(complex.x)
            .putDouble(complex.y)
            .putDouble(complex.z)
            .putFloat(complex.yaw)
            .putFloat(complex.pitch)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Location {
        val world = worldType.fromBuffer(buffer, context).map { Bukkit.getWorld(it) }.orElse(null)
        val x = buffer.getDouble()
        val y = buffer.getDouble()
        val z = buffer.getDouble()
        val yaw = buffer.getFloat()
        val pitch = buffer.getFloat()
        return Location(world, x, y, z, yaw, pitch)
    }
}