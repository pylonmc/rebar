package io.github.pylonmc.rebar.registry.tag

import io.github.pylonmc.rebar.block.BlockTypeWrapper
import io.github.pylonmc.rebar.block.RebarBlockSchema
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.block.BlockType
import org.bukkit.block.data.BlockData

/**
 * A tag that can contain both Vanilla and Rebar block types.
 *
 * For items, see [RebarItemTag].
 */
class RebarBlockTag(private val key: NamespacedKey, blocks: Set<BlockTypeWrapper>) : AppendableTag<BlockTypeWrapper> {
    constructor(key: NamespacedKey, vararg materials: Material) : this(key, materials.map { BlockTypeWrapper.Companion(it) }.toSet())

    private val blocks = blocks.toMutableSet()

    override fun add(value: BlockTypeWrapper) {
        blocks.add(value)
    }

    fun add(material: Material) = add(BlockTypeWrapper.Companion(material))

    fun add(blockData: BlockData) = add(BlockTypeWrapper.Companion(blockData))

    fun add(schema: RebarBlockSchema) = add(BlockTypeWrapper.Companion(schema))

    override fun add(key: NamespacedKey) = add(BlockTypeWrapper.Companion(key))

    override fun isTagged(block: BlockTypeWrapper): Boolean = block in blocks
    fun isTagged(material: Material): Boolean = BlockTypeWrapper.Companion(material) in blocks
    fun isTagged(blockType: BlockType): Boolean = BlockTypeWrapper.Companion(blockType) in blocks
    fun isTagged(blockData: BlockData): Boolean = BlockTypeWrapper.Companion(blockData) in blocks
    fun isTagged(schema: RebarBlockSchema): Boolean = BlockTypeWrapper.Companion(schema) in blocks
    override fun isTagged(key: NamespacedKey): Boolean = BlockTypeWrapper.Companion(key) in blocks
    override fun getValues(): Set<BlockTypeWrapper> = blocks.toSet()
    override fun getKey(): NamespacedKey = key
}