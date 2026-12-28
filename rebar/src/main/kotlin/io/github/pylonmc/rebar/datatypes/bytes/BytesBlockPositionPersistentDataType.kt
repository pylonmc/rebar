package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesOptionalAdapter
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.position.BlockPosition
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.*

object BytesBlockPositionPersistentDataType : BytesPersistentDataType<BlockPosition>() {
    private val worldIdType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_UUID)

    override fun getComplexType(): Class<BlockPosition> = BlockPosition::class.java

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): BlockPosition {
        val worldId = worldIdType.fromBuffer(buffer, context).orElse(null)
        val x = buffer.getInt()
        val y = buffer.getInt()
        val z = buffer.getInt()
        return BlockPosition(worldId, x, y, z)
    }

    override fun toBuffer(complex: BlockPosition, context: PersistentDataAdapterContext): ByteBuffer {
        val worldIdBytes = worldIdType.toArray(Optional.ofNullable(complex.worldId), context)
        val buffer = ByteBuffer.allocate(
            worldIdBytes.size
            + Int.SIZE_BYTES * 3
        )
        return buffer.put(worldIdBytes)
            .putInt(complex.x)
            .putInt(complex.y)
            .putInt(complex.z)
    }
}