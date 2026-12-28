package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import org.joml.Vector3i
import java.nio.ByteBuffer

object BytesVector3iPersistentDataType : BytesPersistentDataType<Vector3i>() {
    override fun getComplexType(): Class<Vector3i> = Vector3i::class.java

    override fun toBuffer(complex: Vector3i, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Int.SIZE_BYTES * 3)
        return buffer.putInt(complex.x)
            .putInt(complex.y)
            .putInt(complex.z)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Vector3i {
        val x = buffer.getInt()
        val y = buffer.getInt()
        val z = buffer.getInt()
        return Vector3i(x, y, z)
    }
}