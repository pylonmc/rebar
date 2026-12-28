package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesOptionalAdapter
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.gui.ProgressItem
import io.github.pylonmc.rebar.util.putBoolean
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer
import java.util.Optional

object BytesProgressItemPersistentDataType : BytesPersistentDataType<ProgressItem>() {
    val timeType = BytesOptionalAdapter(RebarSerializers.B_DURATION)

    override fun getComplexType(): Class<ProgressItem> = ProgressItem::class.java

    override fun toBuffer(complex: ProgressItem, context: PersistentDataAdapterContext): ByteBuffer {
        val itemBytes = RebarSerializers.B_ITEM_STACK.toArray(complex.lastDisplayedItem, context)
        val totalTimeBytes = timeType.toArray(Optional.ofNullable(complex.totalTime), context)
        val buffer = ByteBuffer.allocate(
            itemBytes.size
            + Byte.SIZE_BYTES
            + totalTimeBytes.size
            + Double.SIZE_BYTES
        )
        return buffer.put(itemBytes)
            .putBoolean(complex.countDown)
            .put(totalTimeBytes)
            .putDouble(complex.progress)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): ProgressItem {
        val lastDisplayedItem = RebarSerializers.B_ITEM_STACK.fromBuffer(buffer, context)
        val countDown = buffer.getBoolean()
        val totalTime = timeType.fromBuffer(buffer, context).orElse(null)
        val progress = buffer.getDouble()
        return ProgressItem(lastDisplayedItem, countDown).apply {
            this.totalTime = totalTime
            this.progress = progress
        }
    }
}