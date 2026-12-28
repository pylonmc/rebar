package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import org.bukkit.Bukkit
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesInventoryPersistentDataType : BytesPersistentDataType<Inventory>() {
    override fun getComplexType(): Class<Inventory> = Inventory::class.java

    override fun toBuffer(complex: Inventory, context: PersistentDataAdapterContext): ByteBuffer {
        return ByteBuffer.wrap(ItemStack.serializeItemsAsBytes(complex.contents))
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): Inventory {
        val contents = ItemStack.deserializeItemsFromBytes(buffer.array())
        val inv = Bukkit.createInventory(null, contents.size)
        inv.contents = contents
        return inv
    }
}