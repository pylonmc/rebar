package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesOptionalAdapter
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.position.ChunkPosition
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.*

object BytesChunkPositionPersistentDataType : BytesPersistentDataType<ChunkPosition>() {
    private val worldIdType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_UUID)

    override fun getComplexType(): Class<ChunkPosition> = ChunkPosition::class.java

    override fun toBuffer(complex: ChunkPosition, context: PersistentDataAdapterContext): ByteBuffer {
        val worldIdBytes = worldIdType.toArray(Optional.ofNullable(complex.worldId), context)
        val buffer = ByteBuffer.allocate(
            worldIdBytes.size
            + Int.SIZE_BYTES * 2
        )
        return buffer.put(worldIdBytes)
            .putInt(complex.x)
            .putInt(complex.z)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): ChunkPosition {
        val worldId = worldIdType.fromBuffer(buffer, context).orElse(null)
        val x = buffer.getInt()
        val z = buffer.getInt()
        return ChunkPosition(worldId, x, z)
    }
}