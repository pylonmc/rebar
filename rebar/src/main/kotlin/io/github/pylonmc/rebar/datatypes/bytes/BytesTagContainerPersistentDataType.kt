package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import java.nio.ByteBuffer

object BytesTagContainerPersistentDataType : BytesPersistentDataType<PersistentDataContainer>() {
    override fun getComplexType(): Class<PersistentDataContainer> = PersistentDataContainer::class.java
    override fun toBuffer(complex: PersistentDataContainer, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.wrap(complex.serializeToBytes())
    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): PersistentDataContainer = context.newPersistentDataContainer().apply { readFromBytes(buffer.array()) }
}