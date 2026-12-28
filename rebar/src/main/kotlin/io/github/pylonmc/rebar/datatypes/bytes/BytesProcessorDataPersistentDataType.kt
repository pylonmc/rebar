package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.block.interfaces.ProcessorRebarBlock
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesOptionalAdapter
import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.papermc.paper.datacomponent.item.attribute.AttributeModifierDisplay.override
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.nio.ByteBuffer
import java.util.Optional

object BytesProcessorDataPersistentDataType : BytesPersistentDataType<ProcessorRebarBlock.ProcessorData>() {
    val ticksType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_INTEGER)
    val progressItemType = BytesOptionalAdapter.optionalAdapterFrom(RebarSerializers.B_PROGRESS_ITEM)

    override fun getComplexType(): Class<ProcessorRebarBlock.ProcessorData> = ProcessorRebarBlock.ProcessorData::class.java

    override fun toBuffer(complex: ProcessorRebarBlock.ProcessorData, context: PersistentDataAdapterContext): ByteBuffer {
        val ticksBytes = ticksType.toArray(Optional.ofNullable(complex.processTimeTicks), context)
        val remainingBytes = ticksType.toArray(Optional.ofNullable(complex.processTicksRemaining), context)
        val progressItemBytes = progressItemType.toArray(Optional.ofNullable(complex.progressItem), context)
        val buffer = ByteBuffer.allocate(ticksBytes.size + remainingBytes.size + progressItemBytes.size)
        return buffer.put(ticksBytes)
            .put(remainingBytes)
            .put(progressItemBytes)
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): ProcessorRebarBlock.ProcessorData {
        val processTimeTicks = ticksType.fromBuffer(buffer, context).orElse(null)
        val processTicksRemaining = ticksType.fromBuffer(buffer, context).orElse(null)
        val progressItem = progressItemType.fromBuffer(buffer, context).orElse(null)
        return ProcessorRebarBlock.ProcessorData(processTimeTicks, processTicksRemaining, progressItem)
    }
}
