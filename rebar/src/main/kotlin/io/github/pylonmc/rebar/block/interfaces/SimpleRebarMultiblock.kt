package io.github.pylonmc.rebar.block.interfaces

import io.github.pylonmc.rebar.block.BlockStorage
import io.github.pylonmc.rebar.block.BlockTypeWrapper
import io.github.pylonmc.rebar.block.MultiblockStructure
import io.github.pylonmc.rebar.block.RebarBlock
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.event.RebarBlockPlaceEvent
import io.github.pylonmc.rebar.util.CARDINAL_FACES
import io.github.pylonmc.rebar.util.getRelative
import io.github.pylonmc.rebar.util.position.ChunkPosition
import io.github.pylonmc.rebar.util.position.position
import io.github.pylonmc.rebar.util.rotateVectorToFace
import io.github.pylonmc.rebar.waila.Waila
import io.github.pylonmc.rebar.waila.WailaDisplay
import org.bukkit.*
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.block.data.BlockData
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.util.Vector
import org.jetbrains.annotations.ApiStatus
import org.jetbrains.annotations.MustBeInvokedByOverriders
import org.joml.Vector3i
import java.util.*
import kotlin.math.abs
import kotlin.math.min

/**
 * A multiblock that is made of a predefined set of components.
 *
 * Automatically creates ghost blocks to show how to build your multiblock.
 *
 * Automatically handles different possible rotations of your multiblock.
 *
 * If you need something more flexible, see [RebarMultiblock]. For example,
 * the smeltery in Pylon uses [RebarMultiblock] instead of this interface.
 *
 * As this implements [DirectionalRebarBlock] you must set [DirectionalRebarBlock.facing] in your create constructor.
 *
 * @see RebarMultiblock
 */
interface SimpleRebarMultiblock : RebarMultiblock, GhostBlockHolderRebarBlock, EntityCulledRebarBlock, DirectionalRebarBlock {

    /**
     * Represents a single block of a multiblock.
     */
    open class MultiblockComponent protected constructor(
        open val vanillaBlocks: List<BlockData>,
        open val rebarBlocks: List<NamespacedKey>,
    ) {

        init {
            check(!vanillaBlocks.isEmpty() || !rebarBlocks.isEmpty()) {
                "Multiblock component does not match anything"
            }
        }

        fun matches(block: Block): Boolean {
            val rebarBlock = BlockStorage.get(block)
            if (rebarBlock != null) {
                return rebarBlock.key in rebarBlocks
            }
            return vanillaBlocks.any { block.blockData.matches(it) }
        }

        /**
         * Sets [block] to a 'default' value which matches this MultiblockComponent.
         *
         * For example, if a MultiblockComponent can be grass or dirt, this should set
         * the block to either grass or dirt
         */
        fun placeDefaultBlock(player: Player?, block: Block): Boolean {
            val location = block.location
            if ((!block.type.isAir && !block.isReplaceable)
                    || BlockStorage.isRebarBlock(block)
                    || !block.world.isPositionLoaded(location)
                    || !block.world.worldBorder.isInside(location)) {
                return false
            }

            if (!vanillaBlocks.isEmpty()) {
                block.blockData = vanillaBlocks.first().clone()
                return true
            } else {
                return BlockStorage.placeBlock(
                    block, rebarBlocks.first(),
                    BlockCreateContext.Default(player, block)
                ) != null
            }
        }

        /**
         * Spawns the ghost block that visualises this component
         *
         * @see GhostBlockHolderRebarBlock
         */
        fun spawnGhostBlock(multiblock: GhostBlockHolderRebarBlock, rotatedPosition: Vector3i) {
            multiblock.addGhostBlock(rotatedPosition, vanillaBlocks, rebarBlocks)
            updateGhostBlock(multiblock, rotatedPosition)
        }

        /**
         * Updates the corresponding ghost block's visuals
         */
        fun updateGhostBlock(multiblock: GhostBlockHolderRebarBlock, rotatedPosition: Vector3i) {
            val block = multiblock.block.getRelative(rotatedPosition)
            val color = if (matches(block)) {
                Color.LIME
            } else if (block.isReplaceable && !BlockStorage.isRebarBlock(block)) {
                Color.ORANGE
            } else {
                Color.RED
            }
            multiblock.getVanillaGhostBlockDisplay(rotatedPosition)?.entity?.glowColorOverride = color
            multiblock.getRebarGhostBlockDisplay(rotatedPosition)?.entity?.glowColorOverride = color
            multiblock.getGhostBlockHitbox(rotatedPosition)?.apply { if (color == Color.LIME) hide() else show() }
        }

        companion object {

            @JvmStatic
            fun of(blockDatas: List<BlockData>, rebarBlocks: List<NamespacedKey>) = MultiblockComponent(
                blockDatas, rebarBlocks
            )

            @JvmStatic
            fun of(vararg materials: Material) = MultiblockComponent(
                materials.map { it.createBlockData() }, listOf()
            )

            @JvmStatic
            fun of(vararg blockDatas: BlockData) = MultiblockComponent(
                blockDatas.toList(), listOf()
            )

            @JvmStatic
            fun ofBlockTypeTag(tag: Tag<BlockTypeWrapper>) = of(tag.values.mapTo(mutableSetOf()) { it.key })

            @JvmStatic
            fun ofMaterialTag(tag: Tag<Material>) = of(tag.values.mapTo(mutableSetOf()) { it.key })

            /**
             * Accepts vanilla keys (`minecraft:grass`) or Rebar keys (`pylon:copper_block`)
             */
            @JvmStatic
            fun of(keys: Set<NamespacedKey>): MultiblockComponent {
                val vanilla = keys.filter { it.namespace == "minecraft" }
                    .map { Registry.MATERIAL.getOrThrow(it).createBlockData() }
                val rebar = keys.filter { it.namespace != "minecraft" }
                return MultiblockComponent(vanilla, rebar)
            }

            /**
             * Accepts vanilla keys (`minecraft:grass`) or Rebar keys (`pylon:copper_block`)
             */
            @JvmStatic
            fun of(vararg keys: NamespacedKey) = of(keys.toSet())

            @JvmField
            val AIR = ofMaterialTag(Tag.AIR)
        }
    }

    /**
     * The structure of the multiblock.
     *
     * Any rotation of the structure will be considered valid, unless setFacing has been called, in which case
     * only a multiblock constructed facing in the specified direction will be considered valid.
     *
     * Should this change, you must call [forceMultiblockRefresh]
     */
    val structure: MultiblockStructure

    val components: Map<Vector3i, MultiblockComponent>
        get() = structure.components

    /**
     * Whether the multiblock will override its components' WAILAs with its own. True by default.
     */
    @Suppress("INAPPLICABLE_JVM_NAME")
    @get:JvmName("overrideComponentWailas")
    val overrideComponentWailas: Boolean
        get() = true

    /**
     * Automatically implemented by RebarBlock
     */
    fun getWaila(player: Player): WailaDisplay?

    // Just assumes any rotation of the multiblock is valid, probably not worth the extra logic to account for
    // different facing directions.
    /**
     * Imagine the smallest square containing the multiblock; this is the radius of that square.
     */
    val horizontalRadius
        get() = if (components.isEmpty()) 0 else maxOf(
            abs(components.keys.minOf { it.x }),
            abs(components.keys.minOf { it.z }),
            abs(components.keys.maxOf { it.x }),
            abs(components.keys.maxOf { it.z })
        )

    /**
     * Imagine the smallest cuboid (with equal width and length) containing the multiblock; this is the
     * corner with the lowest X, Y, and Z coordinates.
     */
    val minCorner: Vector3i
        get() = Vector3i(-horizontalRadius, if(components.isEmpty()) 0 else components.keys.minOf { it.y }, -horizontalRadius)

    /**
     * Imagine the smallest cuboid (with equal width and length) containing the multiblock; this is the
     * corner with the highest X, Y, and Z coordinates.
     */
    val maxCorner: Vector3i
        get() = Vector3i(horizontalRadius, if(components.isEmpty()) 0 else components.keys.maxOf { it.y }, horizontalRadius)

    fun getRotatedPosition(position: Vector3i) =
        rotateVectorToFace(position, facing)

    fun getMultiblockBlock(position: Vector3i) =
        block.getRelative(getRotatedPosition(position))

    fun getMultiblockBlock(label: String) =
        structure.labels[label]?.let { block.getRelative(getRotatedPosition(it)) }

    fun getMultiblockBlockOrThrow(label: String) =
        getMultiblockBlock(label) ?: throw IllegalArgumentException("The multiblock does not have a block labelled '$label'")

    fun getMultiblockComponent(position: Vector3i) =
        BlockStorage.get(getMultiblockBlock(position))

    fun getMultiblockComponent(label: String) =
        BlockStorage.get(getMultiblockBlock(label))

    fun <T> getMultiblockComponent(clazz: Class<T>, position: Vector3i) =
        BlockStorage.getAs(clazz, getMultiblockBlock(position))

    fun <T> getMultiblockComponent(clazz: Class<T>, label: String) =
        BlockStorage.getAs(clazz, getMultiblockBlock(label))

    fun getMultiblockComponentOrThrow(position: Vector3i) =
        getMultiblockComponent(position) ?: throw IllegalStateException("There is no Rebar block at $position")

    fun getMultiblockComponentOrThrow(label: String): RebarBlock {
        getMultiblockBlock(label) ?: throw IllegalArgumentException("The multiblock does not have a block labelled '$label'")
        return getMultiblockComponent(label) ?: throw IllegalArgumentException("The block labelled '$label' is not a Rebar block")
    }

    fun <T> getMultiblockComponentOrThrow(clazz: Class<T>, position: Vector3i): T {
        return getMultiblockComponent(clazz, position)
            ?: throw IllegalStateException("There is no Rebar block at $position or it is not of type $clazz")
    }

    fun <T> getMultiblockComponentOrThrow(clazz: Class<T>, label: String): T {
        getMultiblockBlock(label) ?: throw IllegalArgumentException("The multiblock does not have a block labelled $label")
        getMultiblockComponent(label) ?: throw IllegalArgumentException("The block labelled '$label' is not a Rebar block")
        return getMultiblockComponent(clazz, label) ?: throw IllegalArgumentException("The block labelled '$label' is not of type ${clazz.simpleName}")
    }

    override val chunksOccupied: Set<ChunkPosition>
        get() {
            val chunks = mutableSetOf<ChunkPosition>()
            for (relativeX in minCorner.x..(maxCorner.x + 16) step 16) {
                val realRelativeX = min(relativeX, maxCorner.x)
                for (relativeZ in minCorner.z..(maxCorner.z + 16) step 16) {
                    val realRelativeZ = min(relativeZ, maxCorner.z)
                    val otherBlock = block.position + Vector3i(realRelativeX, block.y, realRelativeZ)
                    chunks.add(otherBlock.chunk)
                }
            }
            return chunks
        }

    override fun checkFormed(): Boolean {
        check(facing in CARDINAL_FACES) { "Multiblock's facing must be NORTH, SOUTH, EAST, or WEST" }
        // Actual formed checking logic
        val formed = rotateComponentsToFace(components, facing).all {
            it.value.matches(block.location.add(Vector.fromJOML(it.key)).block)
        }

        for ((position, component) in components) {
            component.updateGhostBlock(this, getRotatedPosition(position))
        }

        return formed
    }

    override fun forceMultiblockRefresh() {
        super.forceMultiblockRefresh()
        removeAllGhostBlocks()
        if (!isFormedAndFullyLoaded()) {
            spawnGhostBlocks()
        }
    }

    @MustBeInvokedByOverriders
    override fun onMultiblockFormed() {
        removeAllGhostBlocks()
        if (overrideComponentWailas) {
            for (position in components.keys) {
                Waila.addWailaOverride(getMultiblockBlock(position), this as RebarBlock)
            }
        }
    }

    @MustBeInvokedByOverriders
    override fun onMultiblockUnformed(partUnloaded: Boolean) {
        if (!partUnloaded) {
            spawnGhostBlocks()
        }
        for (position in components.keys) {
            Waila.removeWailaOverride(getMultiblockBlock(position))
        }
    }

    override fun isPartOfMultiblock(otherBlock: Block): Boolean =
        (otherBlock.position - block.position).toVector3i() in rotateComponentsToFace(components, facing)

    override val culledEntityIds: Iterable<UUID>
        get() = heldEntities.values

    @ApiStatus.Internal
    companion object : Listener {

        private fun SimpleRebarMultiblock.removeAllGhostBlocks() {
            for (name in heldEntities.keys.toList()) {
                val entity = getHeldRebarEntity(name)
                if (entity is GhostBlockHolderRebarBlock.GhostBlock) {
                    removeGhostBlock(entity.position)
                }
            }
        }

        private fun SimpleRebarMultiblock.spawnGhostBlocks() {
            for ((position, component) in components) {
                component.spawnGhostBlock(this, getRotatedPosition(position))
            }
        }

        @EventHandler
        private fun onPlace(event: RebarBlockPlaceEvent) {
            val block = event.rebarBlock
            if (block !is SimpleRebarMultiblock) return
            block.setFacingIfAbsent(BlockFace.NORTH)
            for ((position, component) in block.components) {
                component.spawnGhostBlock(block, block.getRotatedPosition(position))
            }
        }

        @JvmStatic
        fun rotateComponentsToFace(components: Map<Vector3i, MultiblockComponent>, face: BlockFace) =
            components.mapKeys { rotateVectorToFace(it.key, face) }
    }
}