package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import org.joml.Vector3f
import java.nio.ByteBuffer

object BytesVector3fPersistentDataType : BytesPersistentDataType<Vector3f>() {
    override fun getComplexType(): Class<Vector3f> = Vector3f::class.java

    override fun toBuffer(complex: Vector3f, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Float.SIZE_BYTES * 3)
        return buffer.putFloat(complex.x)
            .putFloat(complex.y)
            .putFloat(complex.z)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Vector3f {
        val x = buffer.getFloat()
        val y = buffer.getFloat()
        val z = buffer.getFloat()
        return Vector3f(x, y, z)
    }
}