package io.github.pylonmc.rebar.block

import io.github.pylonmc.rebar.util.asImmutableSet
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Tag
import org.bukkit.block.Block
import org.bukkit.block.data.BlockData
import org.jetbrains.annotations.Contract
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.contract

// TODO maybe switch MultiblockComponent to use this?
class BlockChoice private constructor(val blocks: Set<BlockTypeWrapper>) {

    @OptIn(ExperimentalContracts::class)
    @Contract("null -> false")
    fun matches(block: Block?): Boolean {
        contract { returns(true) implies (block != null) }
        if (block == null) return false
        return blocks.any { it.matches(block) }
    }

    operator fun plus(other: BlockChoice) = BlockChoice(blocks + other.blocks)

    companion object {
        @JvmStatic
        fun ofBlockDatas(vanillaBlocks: Collection<BlockData>) = BlockChoice(vanillaBlocks.mapTo(mutableSetOf(), BlockTypeWrapper::invoke).asImmutableSet())

        @JvmStatic
        fun ofMaterials(materials: Collection<Material>) = BlockChoice(materials.mapTo(mutableSetOf(), BlockTypeWrapper::invoke).asImmutableSet())

        @JvmStatic
        fun ofMaterials(vararg materials: Material) = ofMaterials(materials.asList())

        @JvmStatic
        fun ofMaterialTag(tag: Tag<Material>) = ofMaterials(tag.values)

        @JvmStatic
        fun ofBlockTypeWrapperTag(tag: Tag<BlockTypeWrapper>) = ofBlockTypeWrappers(tag.values)

        @JvmStatic
        fun ofKeys(keys: Collection<NamespacedKey>) = BlockChoice(keys.mapTo(mutableSetOf(), BlockTypeWrapper::invoke).asImmutableSet())

        @JvmStatic
        fun ofKeys(vararg keys: NamespacedKey) = ofKeys(keys.asList())

        @JvmStatic
        fun ofBlockTypeWrappers(wrappers: Collection<BlockTypeWrapper>) = BlockChoice(wrappers.toSet().asImmutableSet())

        @JvmStatic
        fun empty() = BlockChoice(emptySet())
    }
}