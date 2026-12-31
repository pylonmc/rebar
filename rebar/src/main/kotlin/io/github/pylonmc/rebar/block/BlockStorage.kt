package io.github.pylonmc.rebar.block


import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.addon.RebarAddon
import io.github.pylonmc.rebar.block.context.BlockBreakContext
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.block.interfaces.BlockBreakRebarBlockHandler
import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.culling.BlockCullingEngine
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.event.*
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.delayTicks
import io.github.pylonmc.rebar.util.isChunkLoaded
import io.github.pylonmc.rebar.util.isFromAddon
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.github.pylonmc.rebar.util.position.ChunkPosition
import io.github.pylonmc.rebar.util.position.chunkPosition
import io.github.pylonmc.rebar.util.position.position
import io.github.pylonmc.rebar.util.rebarKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.bukkit.*
import org.bukkit.block.Block
import org.bukkit.entity.Item
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.world.ChunkLoadEvent
import org.bukkit.event.world.ChunkUnloadEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataContainer
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.random.Random

/**
 * Welcome to the circus!
 *
 * BlockStorage maintains persistent storage for blocks. Why is this necessary? Due to limitations of
 * Paper/Minecraft, we cannot associate arbitrary data with blocks like we can with entities.
 *
 * BlockStorage guarantees that a chunk's blocks will never be loaded if the chunk is not loaded.
 *
 * We store blocks by chunk, in each chunk's persistent data containers.
 *
 * This works based on chunks rather than individual blocks. When a chunk is loaded, the
 * associated data for all the Rebar blocks in that chunk is loaded. And conversely, when a chunk is
 * unloaded, all the data for that chunk is saved. Additionally, there are autosaves so chunks that
 * are not ever unloaded are still saved occasionally.
 *
 * When saving, we can simply ask the block to write its state to a PDC, then we
 * write that PDC to the chunk. And when loading, we go through each block PDC stored in the chunk,
 * and figure out which block type it is, and then create a new block of that type, using the container
 * to restore the state it had when it was saved.
 *
 * Read AND write access to the loaded block data must be synchronized, as there are multiple fields
 * for loaded blocks. If access is not synchronized, situations may occur where these fields are
 * briefly out of sync. For example, if we unload a chunk, there will be a short delay between
 * deleting the chunk from `blocksByChunk`, and deleting all of its blocks from `blocks`.
 *
 * @see RebarBlock
 */
object BlockStorage : Listener {

    val rebarBlocksKey = rebarKey("blocks", RebarSerializers.LIST.listTypeFrom(RebarSerializers.TAG_CONTAINER))

    // Access to blocks, blocksByChunk, blocksById fields must be synchronized
    // to prevent them briefly going out of sync
    private val blockLock = ReentrantReadWriteLock()

    private val blocks: MutableMap<BlockPosition, RebarBlock> = ConcurrentHashMap()

    // Only contains chunks that have been loaded (including chunks with no Rebar blocks)
    private val blocksByChunk: MutableMap<ChunkPosition, MutableMap<RebarBlockSchema, MutableList<RebarBlock>>> = ConcurrentHashMap()

    private val blocksBySchema: MutableMap<RebarBlockSchema, MutableList<RebarBlock>> = ConcurrentHashMap()

    private val chunkAutosaveTasks: MutableMap<ChunkPosition, Job> = ConcurrentHashMap()

    @JvmStatic
    val loadedBlockPositions: Set<BlockPosition>
        get() = lockBlockRead { blocks.keys.toSet() }

    @JvmStatic
    val loadedChunks: Set<ChunkPosition>
        get() = lockBlockRead { blocksByChunk.keys.toSet() }

    @JvmStatic
    val loadedRebarBlocks: Collection<RebarBlock>
        get() = lockBlockRead { blocks.values.toSet() }

    /**
     * Returns the Rebar block at the given [blockPosition], or null if the block does not exist
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    @JvmStatic
    fun get(blockPosition: BlockPosition?): RebarBlock? {
        if (blockPosition == null) return null
        require(blockPosition.isChunkLoaded) { "You can only get Rebar blocks in loaded chunks" }
        return lockBlockRead { blocks[blockPosition] }
    }

    /**
     * Returns the Rebar block at the given [block], or null if the block does not exist.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    @JvmStatic
    fun get(block: Block?): RebarBlock? = block?.let { get(it.position) }

    /**
     * Returns the Rebar block at the given [location], or null if the block does not exist.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    @JvmStatic
    fun get(location: Location?): RebarBlock? = location?.let { get(it.block) }

    /**
     * Returns the Rebar block (of type [T]) at the given [blockPosition], or null if the block
     * does not exist or is not of the expected class.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    @JvmStatic
    fun <T> getAs(clazz: Class<T>, blockPosition: BlockPosition?): T? {
        val block = get(blockPosition) ?: return null
        if (!clazz.isInstance(block)) {
            return null
        }
        return clazz.cast(block)
    }

    /**
     * Returns the Rebar block (of type [T]) at the given [block], or null if the block
     * does not exist or is not of the expected class.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    @JvmStatic
    fun <T> getAs(clazz: Class<T>, block: Block?): T? = block?.let { getAs(clazz, it.position) }

    /**
     * Returns the Rebar block (of type [T]) at the given [location], or null if the block
     * does not exist or is not of the expected class.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    @JvmStatic
    fun <T> getAs(clazz: Class<T>, location: Location?): T? = location?.let { getAs(clazz, BlockPosition(it)) }

    /**
     * Gets the Rebar block (of type [T]) at the given [blockPosition].
     *
     * Returns null if the block does not exist or is not of the expected class.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    inline fun <reified T> getAs(blockPosition: BlockPosition?): T? =
        getAs(T::class.java, blockPosition)

    /**
     * Returns the Rebar block (of type [T]) at the given [block].
     *
     * Returns null if the block does not exist or is not of the expected class.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    inline fun <reified T> getAs(block: Block?): T? = getAs(T::class.java, block)

    /**
     * Returns the Rebar block (of type [T]) at the given [location].
     *
     * Returns null if the block does not exist or is not of the expected class.
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded
     */
    inline fun <reified T> getAs(location: Location?): T? = getAs(T::class.java, location)

    /**
     * Returns the Rebar block (of type [T]) at the given [blockPosition].
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded or the block is not a Rebar block
     * @throws ClassCastException if the block is not of the expected class
     */
    @JvmStatic
    fun <T> getAsOrThrow(clazz: Class<T>, blockPosition: BlockPosition): T {
        val block = get(blockPosition) ?: throw IllegalArgumentException("No Rebar block found at $blockPosition")
        if (!clazz.isInstance(block)) {
            throw ClassCastException("Block at $blockPosition is not of type ${clazz.simpleName}")
        }
        return clazz.cast(block)
    }

    /**
     * Returns the Rebar block (of type [T]) at the given [block].
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded or the block is not a Rebar block
     * @throws ClassCastException if the block is not of the expected class
     */
    @JvmStatic
    fun <T> getAsOrThrow(clazz: Class<T>, block: Block): T = getAsOrThrow(clazz, block.position)

    /**
     * Returns the Rebar block (of type [T]) at the given [location].
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded or the block is not a Rebar block
     * @throws ClassCastException if the block is not of the expected class
     */
    @JvmStatic
    fun <T> getAsOrThrow(clazz: Class<T>, location: Location): T = getAsOrThrow(clazz, BlockPosition(location))

    /**
     * Returns the Rebar block (of type [T]) at the given [blockPosition].
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded or the block is not a Rebar block
     * @throws ClassCastException if the block is not of the expected class
     */
    inline fun <reified T> getAsOrThrow(blockPosition: BlockPosition): T = getAsOrThrow(T::class.java, blockPosition)

    /**
     * Returns the Rebar block (of type [T]) at the given [block].
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded or the block is not a Rebar block
     * @throws ClassCastException if the block is not of the expected class
     */
    inline fun <reified T> getAsOrThrow(block: Block): T = getAsOrThrow(T::class.java, block)

    /**
     * Returns the Rebar block (of type [T]) at the given [location].
     *
     * @throws IllegalArgumentException if the chunk containing the block is not loaded or the block is not a Rebar block
     * @throws ClassCastException if the block is not of the expected class
     */
    inline fun <reified T> getAsOrThrow(location: Location): T = getAsOrThrow(T::class.java, location)

    private fun flattenedChunkMap(map: MutableMap<RebarBlockSchema, MutableList<RebarBlock>>?): Set<RebarBlock> {
        val set = mutableSetOf<RebarBlock>()
        for ((_, blockList) in map ?: emptyMap()) {
            set.addAll(blockList)
        }

        return set
    }

    /**
     * Returns all the Rebar blocks in the chunk at [chunkPosition].
     *
     * @throws IllegalArgumentException if the chunk is not loaded
     */
    @JvmStatic
    fun getByChunk(chunkPosition: ChunkPosition): Collection<RebarBlock> {
        require(chunkPosition.isLoaded) { "You can only get Rebar blocks in loaded chunks" }
        lockBlockRead {
            val chunkMap = blocksByChunk[chunkPosition] ?: return emptyList()
            return flattenedChunkMap(chunkMap)
        }
    }

    /**
     * Returns all the Rebar blocks in the chunk at [chunkPosition].
     *
     * @throws IllegalArgumentException if the chunk is not loaded
     */
    @JvmStatic
    fun getByChunk(chunkPosition: ChunkPosition, schema: RebarBlockSchema): Collection<RebarBlock> {
        require(chunkPosition.isLoaded) { "You can only get Rebar blocks in loaded chunks" }
        lockBlockRead {
            val blockMap = blocksByChunk[chunkPosition] ?: return emptyList()
            return blockMap[schema]?.toSet() ?: emptyList()
        }
    }

    /**
     * Returns all the Rebar blocks with schema [schema]
     */
    @JvmStatic
    fun getBySchema(schema: RebarBlockSchema): Collection<RebarBlock> = lockBlockRead {
        blocksBySchema[schema].orEmpty().toSet()
    }

    /**
     * Returns all the Rebar blocks whose [Class] inherits [type]
     */
    @JvmStatic
    fun <T> getByType(type: Class<T>): Collection<RebarBlock> = lockBlockRead {
        blocksBySchema.filter { it.key.isType(type) }.values.flatten()
    }

    /**
     * Returns all the Rebar blocks with key [key].
     */
    @JvmStatic
    fun getByKey(key: NamespacedKey): Collection<RebarBlock> =
        getBySchema(RebarRegistry.BLOCKS.getOrThrow(key))

    /**
     * Returns whether the block at [blockPosition] is a Rebar block.
     * Returns false if the chunk at [blockPosition] is not loaded.
     */
    @JvmStatic
    fun isRebarBlock(blockPosition: BlockPosition): Boolean =
        (blockPosition.isChunkLoaded) && get(blockPosition) != null

    /**
     * Returns whether the block at [block] is a Rebar block.
     * Returns false if the chunk at [block] is not loaded.
     */
    @JvmStatic
    fun isRebarBlock(block: Block): Boolean =
        (block.isChunkLoaded) && get(block) != null

    /**
     * Returns whether the block at [location] is a Rebar block
     * Returns false if the chunk at [location] is not loaded.
     */
    @JvmStatic
    fun isRebarBlock(location: Location): Boolean =
        (location.isChunkLoaded) && get(location) != null


    /**
     * Creates a new Rebar block. Only call on the main thread.
     *
     * @return The block that was placed, or null if the block placement was cancelled
     *
     * @throws IllegalArgumentException if the chunk of the given [block] is not
     * loaded, the block already contains a Rebar block, or the block type given by
     * [key] does not exist.
     */
    @JvmStatic
    @JvmOverloads
    fun placeBlock(
        block: Block,
        key: NamespacedKey,
        context: BlockCreateContext = BlockCreateContext.Default(block = block)
    ) = placeBlock(block.position, key, context)

    /**
     * Creates a new Rebar block. Only call on the main thread.
     *
     * @return The block that was placed, or null if the block placement was cancelled
     *
     * @throws IllegalArgumentException if the chunk of the given [location] is not
     * loaded, the block already contains a Rebar block, or the block type given by
     * [key] does not exist.
     */
    @JvmStatic
    @JvmOverloads
    fun placeBlock(
        location: Location,
        key: NamespacedKey,
        context: BlockCreateContext = BlockCreateContext.Default(block = location.block)
    ) = placeBlock(BlockPosition(location), key, context)

    /**
     * Creates a new Rebar block. Only call on the main thread.
     *
     * @return The block that was placed, or null if the block placement was cancelled
     *
     * @throws IllegalArgumentException if the chunk of the given [blockPosition] is not
     * loaded, the block already contains a Rebar block, or the block type given by
     * [key] does not exist.
     */
    @JvmStatic
    @JvmOverloads
    fun placeBlock(
        blockPosition: BlockPosition,
        key: NamespacedKey,
        context: BlockCreateContext = BlockCreateContext.Default(block = blockPosition.block)
    ): RebarBlock? {
        require(blockPosition.isChunkLoaded) { "You can only place Rebar blocks in loaded chunks" }
        require(!isRebarBlock(blockPosition)) { "You cannot place a new Rebar block in place of an existing Rebar blocks" }

        val schema = RebarRegistry.BLOCKS[key]
        require(schema != null) { "Block $key does not exist" }

        if (!PreRebarBlockPlaceEvent(blockPosition.block, schema, context).callEvent()) return null

        return setBlock(blockPosition, schema, context)
    }

    @JvmSynthetic
    internal fun setBlock(
        blockPosition: BlockPosition,
        schema: RebarBlockSchema,
        context: BlockCreateContext
    ) : RebarBlock? {
        if (context.shouldSetType) {
            blockPosition.block.type = schema.material
            if (blockPosition.block.type != schema.material) return null
        }

        @Suppress("UNCHECKED_CAST") // The cast will work - this is checked in the schema constructor
        val block = schema.create(blockPosition.block, context)

        lockBlockWrite {
            check(blockPosition.chunk in blocksByChunk) { "Chunk '${blockPosition.chunk}' must be loaded" }
            blocks[blockPosition] = block
            blocksBySchema.getOrPut(schema, ::mutableListOf).add(block)
            blocksByChunk[blockPosition.chunk]!!.getOrPut(block.schema, ::mutableListOf).add(block)
        }

        RebarBlockPlaceEvent(blockPosition.block, block, context).callEvent()
        block.postInitialise()
        RebarBlockInitializeEvent(blockPosition.block, block).callEvent()
        BlockCullingEngine.insert(block)

        return block
    }

    /**
     * Manually loads Rebar block data at a location from a persistent data container that contains the serialised block. Only call on the main thread.
     *
     * @return The block that was loaded, or null if the block loading was cancelled
     *
     * @throws IllegalArgumentException if the chunk of the given [blockPosition] is not
     * loaded, the block already contains a Rebar block
     */
    @JvmStatic
    fun loadBlock(
        blockPosition: BlockPosition,
        schema: RebarBlockSchema,
        pdcData: PersistentDataContainer
    ): RebarBlock? {
        require(blockPosition.isChunkLoaded) { "You can only place Rebar blocks in loaded chunks" }
        require(!isRebarBlock(blockPosition)) { "You cannot place a new Rebar block in place of an existing Rebar blocks" }

        val block = blockPosition.block
        val context = BlockCreateContext.ManualLoading(block = block)
        if (!PreRebarBlockPlaceEvent(block, schema, context).callEvent()) return null
        if (context.shouldSetType) {
            block.type = schema.material
        }

        val pyBlock = RebarBlock.deserialize(block.world, pdcData)!!

        lockBlockWrite {
            check(blockPosition.chunk in blocksByChunk) { "Chunk '${blockPosition.chunk}' must be loaded" }
            blocks[blockPosition] = pyBlock
            blocksBySchema.getOrPut(schema, ::mutableListOf).add(pyBlock)
            blocksByChunk[blockPosition.chunk]!!.getOrPut(pyBlock.schema, ::mutableListOf).add(pyBlock)
        }

        RebarBlockPlaceEvent(block, pyBlock, context).callEvent()
        BlockCullingEngine.insert(pyBlock)

        return pyBlock
    }

    /**
     * Removes a Rebar block and breaks the physical block in the world.
     * Does nothing if the block is not a Rebar block.
     * Only call on the main thread.
     *
     * @return The items that were dropped by the block being broken or null if the block was not broken.
     *
     * @throws IllegalArgumentException if the chunk of the given [blockPosition] is not
     * loaded.
     */
    @JvmStatic
    @JvmOverloads
    fun breakBlock(
        blockPosition: BlockPosition,
        context: BlockBreakContext = BlockBreakContext.PluginBreak(blockPosition.block)
    ): List<Item>? {
        require(blockPosition.isChunkLoaded) { "You can only break Rebar blocks in loaded chunks" }
        val block = get(blockPosition) ?: return null
        if (!preBreakBlock(block, context)) return null
        return removeBlock(block, blockPosition, context)
    }

    @JvmSynthetic
    internal fun preBreakBlock(
        block: RebarBlock,
        context: BlockBreakContext
    ) : Boolean {
        if (block is BlockBreakRebarBlockHandler && !block.onPreBlockBreak(context)) {
            return false
        }
        return PreRebarBlockBreakEvent(block.block, block, context).callEvent()
    }

    @JvmSynthetic
    internal fun removeBlock(
        block: RebarBlock,
        blockPosition: BlockPosition,
        context: BlockBreakContext
    ) : List<Item> {
        val drops = mutableListOf<ItemStack>()
        if (context.normallyDrops) {
            block.getDropItem(context)?.let { drops.add(it.clone()) }
        }
        if (block is BlockBreakRebarBlockHandler) {
            block.onBlockBreak(drops, context)
        }

        lockBlockWrite {
            blocks.remove(blockPosition)
            blocksBySchema[block.schema]?.remove(block)
            blocksByChunk[blockPosition.chunk]?.get(block.schema)?.remove(block)
        }

        if (context.shouldSetToAir) {
            blockPosition.block.type = Material.AIR
        }
        if (block is BlockBreakRebarBlockHandler) {
            block.onPostBlockBreak(context)
        }

        BlockCullingEngine.remove(block)
        RebarBlockBreakEvent(blockPosition.block, block, context, drops).callEvent()

        val droppedItems = mutableListOf<Item>()
        val dropLocation = block.block.location.add(0.5, 0.1, 0.5)
        for (drop in drops) {
            droppedItems.add(block.block.world.dropItemNaturally(dropLocation, drop))
        }

        return Collections.unmodifiableList(droppedItems)
    }

    /**
     * Removes a Rebar block and breaks the physical block in the world.
     * Does nothing if the block is not a Rebar block.
     * Only call on the main thread.
     *
     * @return The items that were dropped by the block being broken or null if the block was not broken.
     *
     * @throws IllegalArgumentException if the chunk of the given [block] is not
     * loaded.
     */
    @JvmStatic
    @JvmOverloads
    fun breakBlock(block: Block, context: BlockBreakContext = BlockBreakContext.PluginBreak(block)) =
        breakBlock(block.position, context)

    /**
     * Removes a Rebar block and breaks the physical block in the world.
     * Does nothing if the block is not a Rebar block.
     * Only call on the main thread.
     *
     * @return The items that were dropped by the block being broken or null if the block was not broken.
     *
     * @throws IllegalArgumentException if the chunk of the given [block] is not
     * loaded.
     */
    @JvmStatic
    @JvmOverloads
    fun breakBlock(block: RebarBlock, context: BlockBreakContext = BlockBreakContext.PluginBreak(block.block)) =
        breakBlock(block.block, context)

    /**
     * Removes a Rebar block and breaks the physical block in the world.
     * Does nothing if the block is not a Rebar block.
     * Only call on the main thread.
     *
     * @return The items that were dropped by the block being broken or null if the block was not broken.
     *
     * @throws IllegalArgumentException if the chunk of the given [location] is not
     * loaded.
     */
    @JvmStatic
    @JvmOverloads
    fun breakBlock(location: Location, context: BlockBreakContext = BlockBreakContext.PluginBreak(location.block)) =
        breakBlock(BlockPosition(location), context)

    /**
     * Deletes the Rebar block and removes the physical block in the world.
     * Does nothing if the block is not a Rebar block.
     * Only call on the main thread.
     *
     * This differs from [breakBlock] in that it cannot be cancelled and does not drop any items.
     */
    @JvmSynthetic
    internal fun deleteBlock(blockPosition: BlockPosition) {
        require(blockPosition.isChunkLoaded) { "You can only delete Rebar block data in loaded chunks" }

        val block = get(blockPosition) ?: return

        val context = BlockBreakContext.Delete(block.block)
        if (block is BlockBreakRebarBlockHandler) {
            block.onBlockBreak(mutableListOf(), context)
        }

        lockBlockWrite {
            blocks.remove(blockPosition)
            blocksBySchema[block.schema]?.remove(block)
            blocksByChunk[blockPosition.chunk]?.get(block.schema)?.remove(block)
        }

        block.block.type = Material.AIR
        if (block is BlockBreakRebarBlockHandler) {
            block.onPostBlockBreak(context)
        }

        BlockCullingEngine.remove(block)
        RebarBlockBreakEvent(blockPosition.block, block, context, mutableListOf()).callEvent()
    }

    private fun load(world: World, chunk: Chunk): List<RebarBlock> {
        val chunkBlocks = chunk.persistentDataContainer.get(rebarBlocksKey)?.mapNotNull { element ->
            RebarBlock.deserialize(world, element)
        }?.toMutableList() ?: mutableListOf()

        return chunkBlocks
    }

    private fun save(chunk: Chunk, chunkBlocks: Collection<RebarBlock>) {
        val serializedBlocks = chunkBlocks.mapNotNull {
            RebarBlock.serialize(it, chunk.persistentDataContainer.adapterContext)
        }
        chunk.persistentDataContainer.set(rebarBlocksKey, serializedBlocks)
    }

    @EventHandler
    private fun onChunkLoad(event: ChunkLoadEvent) {
        val chunkBlocks = load(event.world, event.chunk)

        lockBlockWrite {
            val chunkPos = event.chunk.position
            blocksByChunk[chunkPos] = mutableMapOf()
            chunkBlocks.forEach { loadedBlock ->
                blocksByChunk[chunkPos]!!
                    .getOrPut(loadedBlock.schema, ::mutableListOf)
                    .add(loadedBlock)
            }

            for (block in chunkBlocks) {
                blocks[block.block.position] = block
                blocksBySchema.computeIfAbsent(block.schema) { mutableListOf() }.add(block)
            }

            // autosaving
            chunkAutosaveTasks[event.chunk.position] = Rebar.scope.launch {

                // Wait a random delay before starting, this is to help smooth out lag from saving
                delay(Random.nextLong(RebarConfig.BLOCK_DATA_AUTOSAVE_INTERVAL_SECONDS * 1000))

                while (true) {
                    lockBlockRead {
                        val blocksInChunk = blocksByChunk[event.chunk.position]
                        check(blocksInChunk != null) { "Block autosave task was not cancelled properly" }
                        save(event.chunk, flattenedChunkMap(blocksInChunk))
                    }
                    delayTicks(RebarConfig.BLOCK_DATA_AUTOSAVE_INTERVAL_SECONDS * 20)
                }
            }
        }

        for (block in chunkBlocks) {
            RebarBlockLoadEvent(block.block, block).callEvent()
            BlockCullingEngine.insert(block)
        }

        RebarChunkBlocksLoadEvent(event.chunk, chunkBlocks.toList()).callEvent()
    }

    @EventHandler
    private fun onChunkUnload(event: ChunkUnloadEvent) {
        val chunkBlocks = lockBlockWrite {
            val chunkBlocks = blocksByChunk.remove(event.chunk.position)
                ?: error("Attempted to save Rebar data for chunk '${event.chunk.position}' but no data is stored")
            for ((_, blockList) in chunkBlocks) {
                for (block in blockList) {
                    blocks.remove(block.block.position)
                    (blocksBySchema[block.schema] ?: continue).remove(block)
                }
            }
            chunkAutosaveTasks.remove(event.chunk.position)?.cancel()
            chunkBlocks
        }

        val flattened = flattenedChunkMap(chunkBlocks)
        save(event.chunk, flattened)

        for (block in flattened) {
            BlockCullingEngine.remove(block)
            RebarBlockUnloadEvent(block.block, block).callEvent()
        }


        RebarChunkBlocksUnloadEvent(event.chunk, flattened.toList()).callEvent()
    }

    /**
     * Unloads blocks from a specific addon.
     * This doesn't actually delete them from memory, but instead converts them into
     * PhantomBlocks so that they are saved. See PhantomBlock for more info.
     */
    @JvmSynthetic
    internal fun cleanup(addon: RebarAddon) = lockBlockWrite {
        fun phantomise(block: RebarBlock): RebarBlock? =
            if (block is PhantomBlock) { // don't try to re-phantomise phantom blocks
                null
            } else if (block.schema.key.isFromAddon(addon)) {
                val pdc = RebarBlock.serialize(block, block.block.chunk.persistentDataContainer.adapterContext)
                RebarBlockUnloadEvent(block.block, block).callEvent()
                RebarBlockSchema.schemaCache[block.block.position] = PhantomBlock.schema
                pdc?.let { PhantomBlock(pdc, block.schema.key, block.block, true) }
            } else {
                null
            }

        val iter = blocks.iterator()
        while (iter.hasNext()) {
            val (position, block) = iter.next()
            try {
                phantomise(block)?.let { phantomBlock ->
                    blocks[position] = phantomBlock
                    blocksBySchema[block.schema]!!.remove(block)
                    blocksBySchema.computeIfAbsent(phantomBlock.schema) { mutableListOf() }.add(phantomBlock)
                    blocksByChunk[position.chunk]!![block.schema]?.remove(block)
                    blocksByChunk[phantomBlock.block.chunkPosition]!!
                        .getOrPut(phantomBlock.schema, ::mutableListOf)
                        .add(phantomBlock)
                }
            } catch (e: Exception) {
                Rebar.logger.severe("Error while cleaning up block at $position from ${addon.key}")
                e.printStackTrace()
            }
        }
    }

    /**
     * Turns the block into a [PhantomBlock] which represents a block which has failed for some reason
     */
    @JvmSynthetic
    internal fun makePhantom(block: RebarBlock): Unit = lockBlockWrite {
        val blockPos = block.block.position
        BlockCullingEngine.remove(block)
        RebarBlockSchema.schemaCache[blockPos] = PhantomBlock.schema
        val pdc = RebarBlock.serialize(block, block.block.chunk.persistentDataContainer.adapterContext) ?: return
        val phantomBlock = PhantomBlock(pdc, block.schema.key, block.block)

        blocks.replace(blockPos, block, phantomBlock)
        blocksBySchema[block.schema]!!.remove(block)
        blocksBySchema.computeIfAbsent(phantomBlock.schema) { mutableListOf() }.add(phantomBlock)
        blocksByChunk[blockPos.chunk]!![block.schema]?.remove(block)
        blocksByChunk[blockPos.chunk]!!
            .getOrPut(phantomBlock.schema, ::mutableListOf)
            .add(phantomBlock)

        RebarBlockPhantomEvent(block.block, block, phantomBlock).callEvent()
    }

    @JvmSynthetic
    internal fun cleanupEverything() {
        for ((chunkPosition, chunkBlocks) in blocksByChunk) {
            try {
                save(chunkPosition.chunk!!, flattenedChunkMap(chunkBlocks))
            } catch (e: Exception) {
                Rebar.logger.severe("Failed to save chunk at $chunkPosition")
                e.printStackTrace()
            }
        }
    }

    private inline fun <T> lockBlockRead(block: () -> T): T {
        blockLock.readLock().lock()
        try {
            return block()
        } finally {
            blockLock.readLock().unlock()
        }
    }

    private inline fun <T> lockBlockWrite(block: () -> T): T {
        blockLock.writeLock().lock()
        try {
            return block()
        } finally {
            blockLock.writeLock().unlock()
        }
    }
}
