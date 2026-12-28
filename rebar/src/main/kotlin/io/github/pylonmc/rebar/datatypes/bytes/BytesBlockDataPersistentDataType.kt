package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesDelegatePersistentDataType
import org.bukkit.Bukkit
import org.bukkit.block.data.BlockData

object BytesBlockDataPersistentDataType : BytesDelegatePersistentDataType<String, BlockData>(RebarSerializers.B_STRING) {
    override fun getComplexType(): Class<BlockData> = BlockData::class.java
    override fun toDelegate(complex: BlockData): String = complex.asString
    override fun fromDelegate(delegate: String): BlockData = Bukkit.createBlockData(delegate)
}