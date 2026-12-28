package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.processor.RebarProcessor
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.putBoolean
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesProcessorPersistentDataType : BytesPersistentDataType<RebarProcessor>() {
    override fun getComplexType(): Class<RebarProcessor> = RebarProcessor::class.java

    override fun toBuffer(complex: RebarProcessor, context: PersistentDataAdapterContext): ByteBuffer {
        return if (complex.durationTicks != null && complex.remainingTicks != null) {
            ByteBuffer.allocate(Byte.SIZE_BYTES + Int.SIZE_BYTES * 2)
                .putBoolean(true)
                .putInt(complex.durationTicks!!)
                .putInt(complex.remainingTicks!!)
        } else {
            ByteBuffer.allocate(Byte.SIZE_BYTES).putBoolean(false)
        }
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): RebarProcessor {
        val processor = RebarProcessor()
        if (buffer.getBoolean()) {
            processor.process = RebarProcessor.RebarProcess(buffer.getInt(), buffer.getInt())
        }
        return processor
    }
}