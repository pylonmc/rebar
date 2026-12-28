package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import org.joml.Vector3d
import java.nio.ByteBuffer

object BytesVector3dPersistentDataType : BytesPersistentDataType<Vector3d>() {
    override fun getComplexType(): Class<Vector3d> = Vector3d::class.java

    override fun toBuffer(complex: Vector3d, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Double.SIZE_BYTES * 3)
        return buffer.putDouble(complex.x)
            .putDouble(complex.y)
            .putDouble(complex.z)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Vector3d {
        val x = buffer.getDouble()
        val y = buffer.getDouble()
        val z = buffer.getDouble()
        return Vector3d(x, y, z)
    }
}