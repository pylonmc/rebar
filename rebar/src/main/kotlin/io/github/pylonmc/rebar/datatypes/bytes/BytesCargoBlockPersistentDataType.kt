package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.block.interfaces.CargoRebarBlock
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesCargoBlockPersistentDataType : BytesPersistentDataType<CargoRebarBlock.Companion.CargoBlockData>() {
    private val groupsType = RebarSerializers.B_MAP.mapTypeFrom(RebarSerializers.B_BLOCK_FACE, RebarSerializers.B_STRING)

    override fun getComplexType(): Class<CargoRebarBlock.Companion.CargoBlockData> = CargoRebarBlock.Companion.CargoBlockData::class.java

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): CargoRebarBlock.Companion.CargoBlockData {
        val groups = groupsType.fromBuffer(buffer, context)
        val transferRate = buffer.getInt()
        return CargoRebarBlock.Companion.CargoBlockData(groups.toMutableMap(), transferRate)
    }

    override fun toBuffer(complex: CargoRebarBlock.Companion.CargoBlockData, context: PersistentDataAdapterContext): ByteBuffer {
        val groupsBytes = groupsType.toArray(complex.groups, context)
        val buffer = ByteBuffer.allocate(groupsBytes.size + Int.SIZE_BYTES)
        return buffer.put(groupsBytes)
            .putInt(complex.transferRate)
    }
}