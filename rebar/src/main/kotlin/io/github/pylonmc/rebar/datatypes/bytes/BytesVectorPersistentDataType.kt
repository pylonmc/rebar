package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.util.Vector
import java.nio.ByteBuffer

object BytesVectorPersistentDataType : BytesPersistentDataType<Vector>() {
    override fun getComplexType(): Class<Vector> = Vector::class.java

    override fun toBuffer(complex: Vector, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Double.SIZE_BYTES * 3)
        return buffer.putDouble(complex.x)
            .putDouble(complex.y)
            .putDouble(complex.z)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Vector {
        val x = buffer.getDouble()
        val y = buffer.getDouble()
        val z = buffer.getDouble()
        return Vector(x, y, z)
    }
}