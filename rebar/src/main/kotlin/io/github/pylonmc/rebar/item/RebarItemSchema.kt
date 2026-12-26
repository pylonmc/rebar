package io.github.pylonmc.rebar.item

import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.block.RebarBlock
import io.github.pylonmc.rebar.block.RebarBlockProcessingResult
import io.github.pylonmc.rebar.block.RebarChunkOwnership
import io.github.pylonmc.rebar.block.RebarPlayerOwnership
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.event.PreRebarBlockPlaceEvent
import io.github.pylonmc.rebar.item.interfaces.VanillaBlockItem
import io.github.pylonmc.rebar.item.research.Research
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.registry.RegistryHandler
import io.github.pylonmc.rebar.util.findConstructorMatching
import io.github.pylonmc.rebar.util.getAddon
import io.github.pylonmc.rebar.util.position.position
import io.github.pylonmc.rebar.util.rebarKey
import org.bukkit.Keyed
import org.bukkit.NamespacedKey
import org.bukkit.inventory.ItemStack
import org.jetbrains.annotations.Contract
import java.lang.invoke.MethodHandle
import kotlin.math.min

/**
 * Stores information about a Rebar item type, including its key, template [ItemStack], class, and
 * any associated blocks.
 *
 * You should not need to use this if you are not working on Rebar.
 */
class RebarItemSchema @JvmOverloads internal constructor(
    val itemClass: Class<out RebarItem>,
    private val template: ItemStack,
    rebarBlockKey: NamespacedKey? = null
) : Keyed, RegistryHandler {

    var rebarBlockKey: NamespacedKey? = rebarBlockKey
        @JvmSynthetic
        internal set

    private val key = template.persistentDataContainer.get(rebarItemKeyKey)
        ?: throw IllegalArgumentException("Provided item stack is not a Rebar item; make sure you are using ItemStackBuilder.defaultBuilder to create the item stack")

    val addon = getAddon(key)
    val isDisabled = key in RebarConfig.DISABLED_ITEMS

    /**
     * Returns the raw [template] of the [RebarItemSchema], this is the template used
     * for all base instances of this item. Modifying this will modify all items
     * created from this schema. **Use with caution.**
     */
    fun getOriginalTemplate(): ItemStack = template

    /**
     * Return's a clone of the [template] [ItemStack]
     */
    @JvmOverloads
    fun createNewItemStack(count: Int = 1): ItemStack = if (count == 1) template.asOne() else template.asQuantity(min(count, template.maxStackSize))

    /**
     * Return's a new instance of the [RebarItem] from the [itemClass] using a copy of the [template] [ItemStack]
     */
    fun createNewRebarItem(): RebarItem = itemClass.cast(loadConstructor.invoke(createNewItemStack()))

    fun <T> isType(clazz: Class<T>): Boolean {
        return clazz.isAssignableFrom(itemClass)
    }

    val research: Research?
        get() = RebarRegistry.RESEARCHES.find { key in it.unlocks }

    @JvmSynthetic
    internal val loadConstructor: MethodHandle = itemClass.findConstructorMatching(ItemStack::class.java)
        ?: throw NoSuchMethodException("Item '$key' (${itemClass.simpleName}) is missing a load constructor (ItemStack)")

    fun prePlace(context: BlockCreateContext): Boolean {
        if (isType(VanillaBlockItem::class.java)) return true
        else if (rebarBlockKey == null) return false

        val blockSchema = RebarRegistry.BLOCKS[rebarBlockKey!!]
        check(blockSchema != null) { "Block $rebarBlockKey not found" }
        check(template.type == blockSchema.material) {
            "Item $key places block $rebarBlockKey and so must have the same type - but the item is of type + ${template.type} while the block is of type ${blockSchema.material}"
        }
        if (BlockStorage.isRebarBlock(context.block)) { // special case: you can place on top of replaceable blocks
            return false
        }

        // TODO: this thing fires twice for some reason, figure out why
        val playerCheck = RebarPlayerOwnership.processedPlacing(key, context)
        if (playerCheck == RebarBlockProcessingResult.DENY) {
            RebarPlayerOwnership.sendError(context.player!!, key)
            return false
        }

        val chunkCheck = RebarChunkOwnership.processedPlacing(key, context)
        if (chunkCheck == RebarBlockProcessingResult.DENY) {
            RebarChunkOwnership.sendError(context.player!!, key)
            return false
        }

        if (playerCheck == chunkCheck && playerCheck == RebarBlockProcessingResult.ALLOW) {
            val player = context.player!!
            RebarPlayerOwnership.getOwnership().add(player.uniqueId, key, context.block.position)
            RebarChunkOwnership.add(key, context)
        }

        return PreRebarBlockPlaceEvent(context.block, blockSchema, context).callEvent()
    }

    /**
     * Attempts to place the block associated with this item.
     *
     * Does nothing if no block is associated with this item.
     */
    fun place(context: BlockCreateContext): RebarBlock? {
        if (isType(VanillaBlockItem::class.java)) return null
        check(rebarBlockKey != null) { "Item $key does not place a block" }
        val blockSchema = RebarRegistry.BLOCKS[rebarBlockKey!!]
        check(blockSchema != null) { "Block $rebarBlockKey not found" }
        return BlockStorage.setBlock(context.block.position, blockSchema, context)
    }

    override fun getKey(): NamespacedKey = key

    override fun equals(other: Any?): Boolean = key == (other as? RebarItemSchema)?.key

    override fun hashCode(): Int = key.hashCode()

    companion object {
        val rebarItemKeyKey = rebarKey("rebar_item_key", RebarSerializers.NAMESPACED_KEY)

        @JvmStatic
        @Contract("null -> null")
        fun fromStack(stack: ItemStack?) : RebarItemSchema? {
            if (stack == null || stack.isEmpty) return null
            val id = stack.persistentDataContainer.get(rebarItemKeyKey)
                ?: return null
            return RebarRegistry.ITEMS[id]
        }
    }
}