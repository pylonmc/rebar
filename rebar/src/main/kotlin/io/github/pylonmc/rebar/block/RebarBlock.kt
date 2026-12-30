package io.github.pylonmc.rebar.block

import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.async.TaskExecutor
import io.github.pylonmc.rebar.async.scopes.RebarBlockTaskScope
import io.github.pylonmc.rebar.block.context.BlockBreakContext
import io.github.pylonmc.rebar.block.context.BlockCreateContext
import io.github.pylonmc.rebar.block.interfaces.DirectionalRebarBlock
import io.github.pylonmc.rebar.block.interfaces.EntityHolderRebarBlock
import io.github.pylonmc.rebar.block.interfaces.GuiRebarBlock
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.content.debug.DebugWaxedWeatheredCutCopperStairs
import io.github.pylonmc.rebar.datatypes.RebarSerializers
import io.github.pylonmc.rebar.entity.packet.BlockTextureEntity
import io.github.pylonmc.rebar.event.RebarBlockDeserializeEvent
import io.github.pylonmc.rebar.event.RebarBlockInitializeEvent
import io.github.pylonmc.rebar.event.RebarBlockSerializeEvent
import io.github.pylonmc.rebar.item.builder.ItemStackBuilder
import io.github.pylonmc.rebar.nms.NmsAccessor
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.util.*
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.github.pylonmc.rebar.util.position.position
import io.github.pylonmc.rebar.waila.WailaDisplay
import io.github.pylonmc.rebar.waila.WailaSupplier
import io.papermc.paper.datacomponent.DataComponentTypes
import net.kyori.adventure.key.Key
import org.bukkit.Keyed
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.data.BlockData
import org.bukkit.entity.ItemDisplay
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataContainer
import org.jetbrains.annotations.MustBeInvokedByOverriders
import java.util.*
import java.util.function.Consumer

/**
 * Represents a Rebar block in the world.
 *
 * All custom Rebar blocks extend this class. Every instance of this class is wrapping a real block
 * in the world, and is stored in [BlockStorage]. All new block *types* must be registered using [register].
 *
 * An implementation of RebarBlock must have two constructors: one that takes a [Block] and a
 * [BlockCreateContext], and one that takes a [Block] and a [PersistentDataContainer]. The first
 * constructor is known as the "create constructor", and is used when the block is created in the world.
 * The second constructor is known as the "load constructor", and is used to reconstruct the block when
 * the chunk containing the block is loaded.
 *
 * @see BlockStorage
 */
open class RebarBlock private constructor(val block: Block) : WailaSupplier, Keyed {

    /**
     * All the data needed to create or load the block.
     */
    val schema = RebarBlockSchema.schemaCache.remove(block.position)!!

    override fun getKey(): NamespacedKey = schema.key

    val nameTranslationKey = schema.nameTranslationKey
    val loreTranslationKey = schema.loreTranslationKey

    /**
     * Set this to `true` if your block should not have a [blockTextureEntity] for custom models/textures.
     *
     * For example, if your block is comprised fully of [ItemDisplay]s, then you may have no need for a texture
     * entity as your existing entities could already support custom models/textures.
     */
    open var disableBlockTextureEntity = false

    /**
     * A packet based [ItemDisplay] sent to players who have `customBlockTextures` enabled.
     *
     * You can override [getBlockTextureProperties] if you have any custom block state properties
     * you want to expose to resource packs for custom models/textures. If those properties change
     * you can call [refreshBlockTextureItem] to update the model accordingly.
     *
     * Upon initialization the entity is set up by [setupBlockTexture] (which can be overridden).
     *
     * Being lazily initialized, if you do not access the entity directly it will only be created
     * when a player with `customBlockTextures` comes within range for the first time. This is to
     * avoid unnecessary entity creation, memory usage, and entity update overhead when no players
     * can actually see it.
     */
    open val blockTextureEntity: BlockTextureEntity? by lazy {
        if (!RebarConfig.BlockTextureConfig.ENABLED || disableBlockTextureEntity) {
            null
        } else {
            setupBlockTexture(NmsAccessor.instance.createBlockTextureEntity(this))
        }
    }

    val defaultItem = schema.defaultItem

    val isChunkLoaded: Boolean
        get() = block.isChunkLoaded

    /**
     * An executor scoped to this block
     */
    val executor = TaskExecutor(schema.addon.executor, RebarBlockTaskScope(this))

    /**
     * This constructor is called when a *new* block is created in the world.
     */
    constructor(block: Block, @Suppress("unused") context: BlockCreateContext) : this(block)

    /**
     * This constructor is called when the block is loaded. For example, if the server
     * restarts, we need to create a new RebarBlock instance, and we'll do it with this
     * constructor.
     *
     * You should only load data in this constructor. If you need to do any extra logic on
     * load for whatever reason, it's recommended to do it in [postLoad] to make sure all
     * data associated with your block that you don't directly control (such as inventories,
     * associated entities, fluid tank data, etc) has been loaded.
     *
     * @see PersistentDataContainer
     */
    constructor(block: Block, @Suppress("unused") pdc: PersistentDataContainer) : this(block)

    /**
     * Called after the load constructor.
     *
     * This is necessary because "external" stuff like [GuiRebarBlock], [io.github.pylonmc.rebar.block.interfaces.FluidBufferRebarBlock]
     * and [EntityHolderRebarBlock] load their data *after* the load constructor is called.
     * If you need to use data from these interfaces (such as the amount of fluid stored in
     * a [io.github.pylonmc.rebar.block.interfaces.FluidBufferRebarBlock]), you must use this
     * instead of using the data in the load constructor.
     */
    protected open fun postLoad() {}

    /**
     * Called after both the create constructor and the load constructor.
     *
     * Use this to initialise stuff which must always be initialised, like creating logistics
     * groups (see [io.github.pylonmc.rebar.block.interfaces.LogisticRebarBlock]).
     *
     * Called before [postLoad], after [io.github.pylonmc.rebar.event.RebarBlockPlaceEvent],
     * after [RebarBlockDeserializeEvent], and
     * before [io.github.pylonmc.rebar.event.RebarBlockLoadEvent]
     */
    open fun postInitialise() {}

    /**
     * Is true if this block has not been unloaded, broken, or phantomized
     */
    val stillExists: Boolean
        @JvmName("stillExists")
        get() = BlockStorage.get(block) === this

    fun getBlockData() = getBlockDataAs(BlockData::class.java)

    fun <D : BlockData> getBlockDataAs(dataType: Class<D>) = block.getBlockData(dataType)

    @JvmSynthetic
    inline fun <reified D : BlockData> getBlockDataAs() = block.getBlockData(D::class.java)

    @JvmOverloads
    fun editBlockData(editor: Consumer<BlockData>, applyPhysics: Boolean = true) = editBlockDataAs(BlockData::class.java, editor, applyPhysics)

    @JvmOverloads
    fun <D : BlockData> editBlockDataAs(dataType: Class<D>, editor: Consumer<D>, applyPhysics: Boolean = true) {
        block.editBlockDataAs(dataType, editor, applyPhysics)
    }

    inline fun <reified D : BlockData> editBlockDataAs(editor: Consumer<D>, applyPhysics: Boolean = true) {
        block.editBlockDataAs(editor, applyPhysics)
    }

    /**
     * Used to initialize [blockTextureEntity].
     *
     * By default, this method sets the item display to be at the center of the block, using the
     * item returned by [getBlockTextureItem] (or a barrier if none is provided), set's its item
     * model to air, making it invisible for players without a resource pack, scales in all
     * directions to prevent z-fighting with the vanilla block model, and maxes its brightness.
     * It sets the display type to be "fixed".
     */
    protected open fun setupBlockTexture(entity: BlockTextureEntity): BlockTextureEntity = entity.apply {
        // TODO: Add a way to easily just change the transformation of the entity, without having to override this method entirely
        val item = getBlockTextureItem()
        item.setData(DataComponentTypes.ITEM_MODEL, Key.key("air"))
        itemStack = item
        itemDisplayTransform = ItemDisplay.ItemDisplayTransform.FIXED
        entity.spawn()
    }

    /**
     * Call this method to refresh the block texture entity's item to be the result of
     * [getBlockTextureItem], or a barrier if that returns null.
     */
    fun refreshBlockTextureItem() {
        blockTextureEntity?.let {
            it.itemStack = getBlockTextureItem()
        }
    }

    /**
     * Returns a map of custom block state properties to be used for the block texture item.
     * These properties will be merged with the vanilla block state properties of the block.
     *
     * Your map should be in the form of `propertyName -> (propertyValue, numberOfPossibleValues)`.
     * For example, if you have a property called "facing" that can be "up", "down", "north", "south", "east", or "west",
     * you may return `mapOf("facing" to ("north", 6))`.
     *
     * When overriding this method you most likely want to work off the result of `super.getBlockTextureProperties()`
     * instead of returning a new map entirely, to ensure that any properties provided by superclasses
     * are preserved. (e.g. [DirectionalRebarBlock])
     */
    @MustBeInvokedByOverriders
    open fun getBlockTextureProperties(): MutableMap<String, Pair<String, Int>> {
        val properties = mutableMapOf<String, Pair<String, Int>>()
        if (this is DirectionalRebarBlock) {
            try {
                properties["facing"] = facing.name.lowercase() to IMMEDIATE_FACES.size
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return properties
    }

    /**
     * Returns the item that should be used to display the block's texture.
     *
     * By default, returns the rebar item with the same key as the block, marked with the
     * [rebarBlockTextureEntityKey], or if there is no matching rebar item, an item with
     * the block material & key. The item will also have custom model data with
     * the vanilla block state properties of the block, merged with any custom
     * properties provided by the block. (see [getBlockTextureProperties])
     * This allows resource packs to provide different models/textures for different
     * block states.
     *
     * It is recommended to only override this method if you definitely need to, for
     * most use cases you should only ever need to override [getBlockTextureProperties].
     *
     * @return the item that should be used to display the block's texture
     */
    open fun getBlockTextureItem(): ItemStack {
        val builder = if (defaultItem != null) {
            ItemStackBuilder.of(defaultItem.createNewItemStack())
        } else {
            ItemStackBuilder.of(schema.material)
                .addCustomModelDataString(key.toString())
        }

        return builder.apply {
            editPdc { it.set(rebarBlockTextureEntityKey, RebarSerializers.BOOLEAN, true) }
            val properties = NmsAccessor.instance.getStateProperties(block, getBlockTextureProperties())
            for ((property, value) in properties) {
                addCustomModelDataString("$property=$value")
            }
            set(DataComponentTypes.ITEM_MODEL, Key.key("air"))
        }.build()
    }

    /**
     * WAILA is the text that shows up when looking at a block to tell you what the block is.
     *
     * This will only be called for the player if the player has WAILA enabled.
     *
     * @return the WAILA configuration, or null if WAILA should not be shown for this block.
     */
    override fun getWaila(player: Player): WailaDisplay? {
        return WailaDisplay.of(this, player)
    }

    /**
     * Returns the item that the block should drop.
     *
     * By default, returns the item with the same key as the block only if
     * [BlockBreakContext.normallyDrops] is true, and null otherwise.
     *
     * @return the item the block should drop, or null if none
     */
    open fun getDropItem(context: BlockBreakContext): ItemStack? {
        return if (context.normallyDrops) {
            defaultItem?.createNewItemStack()
        } else {
            null
        }
    }

    /**
     * Returns the item that should be given when the block is middle clicked.
     *
     * By default, returns the item with the same key as the block only if
     * [BlockBreakContext.normallyDrops] is true, and null otherwise.
     *
     * @return the item the block should give when middle clicked, or null if none
     */
    open fun getPickItem(player: Player) = defaultItem?.createNewItemStack()

    /**
     * Called when debug info is requested for the block by someone
     * using the [DebugWaxedWeatheredCutCopperStairs]. If there is
     * any transient data that can be useful for debugging, you're
     * encouraged to serialize it here.
     *
     * Defaults to a normal [write] call.
     */
    open fun writeDebugInfo(pdc: PersistentDataContainer) = write(pdc)

    /**
     * Called when the block is saved.
     *
     * Put any logic to save the data in the block here.
     *
     * *Do not assume that when this is called, the block is being unloaded.* This
     * may be called for other reasons, such as when a player right clicks with
     * [DebugWaxedWeatheredCutCopperStairs].
     * Instead, implement [io.github.pylonmc.rebar.block.interfaces.UnloadRebarBlockHandler] and
     * use [io.github.pylonmc.rebar.block.interfaces.UnloadRebarBlockHandler.onUnload].
     */
    open fun write(pdc: PersistentDataContainer) {}

    /**
     * Returns settings associated with the block.
     *
     * Shorthand for `ConfigSection.fromSettings(getKey())`
     */
    fun getSettings() = ConfigSection.fromSettings(key)

    /**
     * Shorthand for getSettings().get(...)
     */
    fun <T> getSetting(key: String, adapter: ConfigAdapter<T>)
        = getSettings().get(key, adapter)

    /**
     * Shorthand for getSettings().get(...)
     */
    fun <T> getSetting(key: String, adapter: ConfigAdapter<T>, defaultValue: T)
        = getSettings().get(key, adapter, defaultValue)

    /**
     * Shorthand for getSettings().get(...)
     */
    fun <T> getSetting(key: String, adapter: ConfigAdapter<T>, defaultValue: () -> T)
        = getSettings().get(key, adapter, defaultValue)

    /**
     * Shorthand for getSettings().getOrThrow(...)
     */
    fun <T> getSettingOrThrow(key: String, adapter: ConfigAdapter<T>)
        = getSettings().getOrThrow(key, adapter)

    companion object {

        @JvmStatic
        val rebarBlockTextureEntityKey = rebarKey("rebar_block_texture_entity")

        @JvmStatic
        val rebarBlockKeyKey = rebarKey("rebar_block_key", RebarSerializers.NAMESPACED_KEY)

        @JvmStatic
        val rebarBlockPositionKey = rebarKey("position", RebarSerializers.LONG)

        @get:JvmStatic
        val Block.rebarBlock: RebarBlock?
            get() = BlockStorage.get(this)

        @get:JvmStatic
        val Block.isVanillaBlock: Boolean
            get() = BlockStorage.get(this) == null

        /**
         * Registers a new block type with Rebar.
         *
         * @param key A unique key that identifies this type of block
         * @param material The material to use as the block. This must match the material
         * of the item(s) that place the block.
         * @param blockClass The class extending [RebarBlock] that represents a block
         * of this type in the world.
         */
        @JvmStatic
        fun register(blockClass: Class<out RebarBlock>, material: Material, key: NamespacedKey) {
            val schema = RebarBlockSchema(key, material, blockClass)
            RebarRegistry.BLOCKS.register(schema)
        }

        @JvmSynthetic
        inline fun <reified T : RebarBlock> register(material: Material, key: NamespacedKey) =
            register(T::class.java, material, key)

        @JvmSynthetic
        internal fun serialize(
            block: RebarBlock,
            context: PersistentDataAdapterContext
        ): PersistentDataContainer? {
            return try {
                // See PhantomBlock docs for why we do this
                if (block is PhantomBlock) {
                    return block.pdc
                }

                val pdc = context.newPersistentDataContainer()
                pdc.set(rebarBlockKeyKey, block.schema.key)
                pdc.set(rebarBlockPositionKey, block.block.position.asLong)

                block.write(pdc)
                RebarBlockSerializeEvent(block.block, block, pdc, false).callEvent()

                pdc
            } catch (e: Exception) {
                Rebar.logger.severe { "Failed to save block at ${block.block.location} of type ${block.key}" }
                e.printStackTrace()
                null
            }
        }

        @JvmSynthetic
        internal fun deserialize(
            world: World,
            pdc: PersistentDataContainer
        ): RebarBlock? {
            // Stored outside of the try block so they are displayed in error messages once acquired
            var key: NamespacedKey? = null
            var position: BlockPosition? = null

            try {
                key = pdc.get(rebarBlockKeyKey) ?: error("Block PDC does not contain ID")

                position = pdc.get(rebarBlockPositionKey)?.let {
                    BlockPosition(world, it)
                } ?: error("Block PDC does not contain position")

                // We fail silently here because this may trigger if an addon is removed or fails to load.
                // In this case, we don't want to delete the data, and we also don't want to spam errors.
                // See PhantomBlock docs for why PhantomBlock is returned rather than null.
                val schema = RebarRegistry.BLOCKS[key]
                if (schema == null) {
                    RebarBlockSchema.schemaCache[position] = PhantomBlock.schema
                    return PhantomBlock(pdc, key, position.block)
                }

                // We can assume this function is only going to be called when the block's world is loaded, hence the asBlock!!
                @Suppress("UNCHECKED_CAST") // The cast will work - this is checked in the schema constructor
                val block = schema.load(position.block, pdc)

                RebarBlockDeserializeEvent(block.block, block, pdc).callEvent()
                block.postInitialise()
                RebarBlockInitializeEvent(block.block, block).callEvent()
                block.postLoad()
                return block
            } catch (t: Throwable) {
                Rebar.logger.severe("Error while loading block $key at $position")
                t.printStackTrace()
                return if (key != null && position != null) {
                    RebarBlockSchema.schemaCache[position] = PhantomBlock.schema
                    PhantomBlock(pdc, key, position.block)
                } else {
                    null
                }
            }
        }

        private val blockErrMap: MutableMap<RebarBlock, Int> = WeakHashMap()

        @JvmSynthetic
        internal fun logBlockErr(occasion: String, e: Throwable, block: RebarBlock) {
            Rebar.logger.severe("Error when handling block(${block.key}, ${block.block.location}) $occasion: ${e.localizedMessage}")
            if (RebarConfig.FULL_ERROR_STACK_TRACES) e.printStackTrace()
            blockErrMap.merge(block, 1, Int::plus)
            if (blockErrMap[block]!! > RebarConfig.ALLOWED_BLOCK_ERRORS) {
                BlockStorage.makePhantom(block)
            }
        }
    }
}