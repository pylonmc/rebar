package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.culling.PlayerCullingConfig
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesPlayerCullingConfigPersistentDataType : BytesPersistentDataType<PlayerCullingConfig>() {
    override fun getComplexType(): Class<PlayerCullingConfig> = PlayerCullingConfig::class.java

    override fun toBuffer(complex: PlayerCullingConfig, context: PersistentDataAdapterContext): ByteBuffer {
        val buffer = ByteBuffer.allocate(Int.SIZE_BYTES * 6)
        return buffer.putInt(complex.updateInterval)
            .putInt(complex.hiddenInterval)
            .putInt(complex.visibleInterval)
            .putInt(complex.alwaysShowRadius)
            .putInt(complex.cullRadius)
            .putInt(complex.maxOccludingCount)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): PlayerCullingConfig {
        val updateInterval = buffer.getInt()
        val hiddenInterval = buffer.getInt()
        val visibleInterval = buffer.getInt()
        val alwaysShowRadius = buffer.getInt()
        val cullRadius = buffer.getInt()
        val maxOccludingCount = buffer.getInt()
        return PlayerCullingConfig(updateInterval, hiddenInterval, visibleInterval, alwaysShowRadius, cullRadius, maxOccludingCount)
    }
}