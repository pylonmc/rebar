package io.github.pylonmc.rebar.datatypes.bytes

import io.github.pylonmc.rebar.datatypes.bytes.providers.BytesPersistentDataType
import io.github.pylonmc.rebar.util.getBoolean
import io.github.pylonmc.rebar.util.getBytes
import io.github.pylonmc.rebar.util.putBoolean
import io.github.pylonmc.rebar.util.putBytes
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataAdapterContext
import java.nio.ByteBuffer

object BytesItemStackPersistentDataType : BytesPersistentDataType<ItemStack>() {
    override fun getComplexType(): Class<ItemStack> = ItemStack::class.java

    override fun toBuffer(complex: ItemStack, context: PersistentDataAdapterContext): ByteBuffer {
        return if (complex.isEmpty) {
            ByteBuffer.allocate(Byte.SIZE_BYTES).putBoolean(false)
        } else {
            val itemBytes = complex.serializeAsBytes()
            val buffer = ByteBuffer.allocate(
                Byte.SIZE_BYTES
                + Int.SIZE_BYTES + itemBytes.size
            )
            buffer.putBoolean(true)
                .putBytes(itemBytes)
        }
    }

    override fun fromBuffer(buffer: ByteBuffer, context: PersistentDataAdapterContext): ItemStack {
        return if (buffer.getBoolean()) {
            ItemStack.deserializeBytes(buffer.getBytes())
        } else {
            ItemStack.empty()
        }
    }
}
