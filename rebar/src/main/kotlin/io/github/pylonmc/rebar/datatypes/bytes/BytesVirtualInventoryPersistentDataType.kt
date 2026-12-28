package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.persistence.PersistentDataAdapterContext
import xyz.xenondevs.invui.inventory.VirtualInventory
import java.nio.ByteBuffer

object BytesVirtualInventoryPersistentDataType : BytesPersistentDataType<VirtualInventory>() {
    override fun getComplexType(): Class<VirtualInventory> = VirtualInventory::class.java
    override fun toBuffer(complex: VirtualInventory, context: PersistentDataAdapterContext): ByteBuffer = ByteBuffer.wrap(complex.serialize())
    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): VirtualInventory = VirtualInventory.deserialize(buffer.array())
}