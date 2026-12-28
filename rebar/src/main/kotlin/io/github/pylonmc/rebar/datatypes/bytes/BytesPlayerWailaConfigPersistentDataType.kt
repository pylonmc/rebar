package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.putBoolean
import io.github.pylonmc.rebar.waila.PlayerWailaConfig
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesPlayerWailaConfigPersistentDataType : BytesPersistentDataType<PlayerWailaConfig>() {
    override fun getComplexType(): Class<PlayerWailaConfig> = PlayerWailaConfig::class.java

    override fun toBuffer(complex: PlayerWailaConfig, context: PersistentDataAdapterContext): ByteBuffer {
        val typeBytes = RebarSerializers.B_WAILA_TYPE.toArray(complex.type, context)
        val buffer = ByteBuffer.allocate(Byte.SIZE_BYTES * 2 + typeBytes.size)
        return buffer.putBoolean(complex.enabled)
            .putBoolean(complex.vanillaWailaEnabled)
            .put(typeBytes)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): PlayerWailaConfig {
        val enabled = buffer.getBoolean()
        val vanillaWailaEnabled = buffer.getBoolean()
        val type = RebarSerializers.B_WAILA_TYPE.fromBuffer(buffer, context)
        return PlayerWailaConfig(enabled, vanillaWailaEnabled, type)
    }
}