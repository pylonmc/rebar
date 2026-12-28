package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.fluid.FluidPointType
import io.github.pylonmc.rebar.fluid.VirtualFluidPoint
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesFluidConnectionPointPersistentDataType : BytesPersistentDataType<VirtualFluidPoint>() {
    private val typeType = RebarSerializers.B_ENUM.enumTypeFrom<FluidPointType>()
    private val pointsType = RebarSerializers.B_SET.setTypeFrom(RebarSerializers.B_UUID)

    override fun getComplexType(): Class<VirtualFluidPoint> = VirtualFluidPoint::class.java

    override fun toBuffer(complex: VirtualFluidPoint, context: PersistentDataAdapterContext): ByteBuffer {
        val idBytes = RebarSerializers.B_UUID.toArray(complex.id, context)
        val positionBytes = RebarSerializers.B_BLOCK_POSITION.toArray(complex.position, context)
        val typeBytes = typeType.toArray(complex.type, context)
        val pointsBytes = pointsType.toArray(complex.connectedPoints, context)
        val buffer = ByteBuffer.allocate(
            idBytes.size
                + positionBytes.size
                + typeBytes.size
                + pointsBytes.size
        )
        return buffer.put(idBytes)
            .put(positionBytes)
            .put(typeBytes)
            .put(pointsBytes)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): VirtualFluidPoint {
        val id = RebarSerializers.B_UUID.fromBuffer(buffer, context)
        val position = RebarSerializers.B_BLOCK_POSITION.fromBuffer(buffer, context)
        val type = typeType.fromBuffer(buffer, context)
        val points = pointsType.fromBuffer(buffer, context)
        return VirtualFluidPoint(id, position, type, points.toMutableSet())
    }
}