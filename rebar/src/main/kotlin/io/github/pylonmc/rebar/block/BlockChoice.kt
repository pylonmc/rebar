package io.github.pylonmc.rebar.block

import io.github.pylonmc.rebar.registry.RebarRegistry
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.Tag
import org.bukkit.block.Block
import org.bukkit.block.data.BlockData
import org.jetbrains.annotations.Contract
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

// TODO maybe switch MultiblockComponent to use this?
class BlockChoice private constructor(
    val vanillaBlocks: Set<BlockData>,
    val rebarBlocks: Set<NamespacedKey>,
) {

    @OptIn(ExperimentalContracts::class)
    @Contract("null -> false")
    fun matches(block: Block?): Boolean {
        contract { returns(true) implies (block != null) }
        if (block == null) return false
        val rebarBlock = BlockStorage.get(block)
        if (rebarBlock != null) return rebarBlock.key in rebarBlocks
        val blockData = block.blockData
        return vanillaBlocks.any { blockData.matches(it) }
    }

    operator fun plus(other: BlockChoice) = BlockChoice(vanillaBlocks + other.vanillaBlocks, rebarBlocks + other.rebarBlocks)

    companion object {
        @JvmStatic
        fun ofBlockDatas(vanillaBlocks: Collection<BlockData>) = BlockChoice(vanillaBlocks.toSet(), emptySet())

        @JvmStatic
        fun ofMaterials(materials: Collection<Material>) = BlockChoice(materials.map { it.createBlockData() }.toSet(), emptySet())

        @JvmStatic
        fun ofMaterials(vararg materials: Material) = ofMaterials(materials.asList())

        @JvmStatic
        fun ofMaterialTag(tag: Tag<Material>) = ofMaterials(tag.values)

        @JvmStatic
        fun ofBlockTypeWrapperTag(tag: Tag<BlockTypeWrapper>) = ofBlockTypeWrappers(tag.values)

        @JvmStatic
        fun ofKeys(keys: Collection<NamespacedKey>): BlockChoice {
            val vanilla = keys.filter { it.namespace == NamespacedKey.MINECRAFT_NAMESPACE }
                .map { Registry.MATERIAL.getOrThrow(it).createBlockData() }
                .toSet()
            val rebar = keys.filter { it.namespace != NamespacedKey.MINECRAFT_NAMESPACE }.toSet()
            for (key in rebar) {
                if (key !in RebarRegistry.BLOCKS) {
                    throw IllegalArgumentException("Unknown block '$key'")
                }
            }
            return BlockChoice(vanilla, rebar)
        }

        @JvmStatic
        fun ofKeys(vararg keys: NamespacedKey) = ofKeys(keys.asList())

        @JvmStatic
        fun ofBlockTypeWrappers(wrappers: Collection<BlockTypeWrapper>) = BlockChoice(
            wrappers.filterIsInstance<BlockTypeWrapper.Vanilla>().map { it.blockData }.toSet(),
            wrappers.filterIsInstance<BlockTypeWrapper.Rebar>().map { it.key }.toSet()
        )

        @JvmStatic
        fun empty() = BlockChoice(emptySet(), emptySet())
    }
}