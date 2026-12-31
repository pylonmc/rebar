package io.github.pylonmc.rebar.nms

import com.destroystokyo.paper.event.player.PlayerRecipeBookClickEvent
import com.mojang.brigadier.StringReader
import com.mojang.brigadier.exceptions.CommandSyntaxException
import io.github.pylonmc.rebar.Rebar
import io.github.pylonmc.rebar.async.PlayerScope
import io.github.pylonmc.rebar.block.RebarBlock
import io.github.pylonmc.rebar.entity.packet.BlockTextureEntity
import io.github.pylonmc.rebar.i18n.PlayerTranslationHandler
import io.github.pylonmc.rebar.item.ItemTypeWrapper
import io.github.pylonmc.rebar.item.RebarItemSchema
import io.github.pylonmc.rebar.item.loot.LootTableResultBuilder
import io.github.pylonmc.rebar.nms.entity.BlockTextureEntityImpl
import io.github.pylonmc.rebar.nms.inventory.KeyedContainerListener
import io.github.pylonmc.rebar.nms.packet.PlayerPacketHandler
import io.github.pylonmc.rebar.nms.recipe.AccessibleCachedCheck
import io.github.pylonmc.rebar.nms.recipe.HandlerRecipeBookClick
import io.github.pylonmc.rebar.util.position.BlockPosition
import io.papermc.paper.adventure.PaperAdventure
import io.papermc.paper.datacomponent.DataComponentType
import io.papermc.paper.datacomponent.PaperDataComponentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.kyori.adventure.text.Component
import net.minecraft.commands.arguments.EntityArgument
import net.minecraft.commands.arguments.item.ItemParser
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.TextComponentTagVisitor
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket
import net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket
import net.minecraft.resources.ResourceKey
import net.minecraft.server.MinecraftServer
import net.minecraft.world.inventory.AbstractCraftingMenu
import net.minecraft.world.inventory.RecipeBookMenu.PostPlaceAction
import net.minecraft.world.item.crafting.RecipeManager
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity
import net.minecraft.world.level.block.entity.FurnaceBlockEntity
import net.minecraft.world.level.block.entity.SmokerBlockEntity
import net.minecraft.world.level.block.state.properties.Property
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.command.CommandSender
import org.bukkit.craftbukkit.CraftEquipmentSlot
import org.bukkit.craftbukkit.CraftLootTable
import org.bukkit.craftbukkit.CraftRegistry
import org.bukkit.craftbukkit.CraftWorld
import org.bukkit.craftbukkit.block.CraftBlock
import org.bukkit.craftbukkit.block.CraftBlockEntityState
import org.bukkit.craftbukkit.block.data.CraftBlockData
import org.bukkit.craftbukkit.command.VanillaCommandWrapper
import org.bukkit.craftbukkit.damage.CraftDamageSource
import org.bukkit.craftbukkit.entity.CraftEntity
import org.bukkit.craftbukkit.entity.CraftLivingEntity
import org.bukkit.craftbukkit.entity.CraftPlayer
import org.bukkit.craftbukkit.inventory.CraftInventory
import org.bukkit.craftbukkit.inventory.CraftInventoryView
import org.bukkit.craftbukkit.inventory.CraftItemStack
import org.bukkit.craftbukkit.inventory.CraftItemType
import org.bukkit.craftbukkit.persistence.CraftPersistentDataContainer
import org.bukkit.craftbukkit.util.CraftNamespacedKey
import org.bukkit.entity.Entity
import org.bukkit.entity.LivingEntity
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryView
import org.bukkit.inventory.ItemStack
import org.bukkit.loot.LootTable
import org.bukkit.persistence.PersistentDataContainer
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.reflect.Field
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Function
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.math.max
import kotlin.math.min
import com.mojang.datafixers.util.Pair as NmsPair
import net.minecraft.core.component.DataComponentType as NmsDataComponentType
import net.minecraft.world.entity.EquipmentSlot as NmsEquipmentSlot
import net.minecraft.world.item.ItemStack as NmsItemStack

/**
 * Documentation is in [NmsAccessor].
 *
 * @see NmsAccessor
 */
@Suppress("unused", "UnstableApiUsage")
object NmsAccessorImpl : NmsAccessor {

    // We use both the field and the handle because the handle will have significantly better performance
    // getting the field value but cannot be used for setting so we still need the raw field.
    // (even if we used a VarHandle, because the field is normally final, setting will not work)
    private val furnaceQuickCheckField: Field
    private val furnaceQuickCheckHandle: MethodHandle

    init {
        try {
            furnaceQuickCheckField = AbstractFurnaceBlockEntity::class.java.getDeclaredField("quickCheck")
            furnaceQuickCheckField.isAccessible = true

            val methodHandles = MethodHandles.privateLookupIn(AbstractFurnaceBlockEntity::class.java, MethodHandles.lookup())
            furnaceQuickCheckHandle = methodHandles.unreflectGetter(furnaceQuickCheckField)
        } catch (e: Throwable) {
            Rebar.logger.severe("Failed to access furnace quick check: ${e.message}")
            throw RuntimeException(e)
        }
    }

    private val players = ConcurrentHashMap<UUID, PlayerPacketHandler>()

    override fun damageItem(itemStack: ItemStack, amount: Int, world: World, onBreak: (Material) -> Unit, force: Boolean) {
        (itemStack as CraftItemStack).handle.hurtAndBreak(amount, (world as CraftWorld).handle, null, { brokenStack: NmsItemStack ->
            onBreak(CraftItemType.minecraftToBukkit(brokenStack.item))
        }, force)
    }

    override fun damageItem(itemStack: ItemStack, amount: Int, entity: LivingEntity, slot: EquipmentSlot, force: Boolean) {
        (itemStack as CraftItemStack).handle.hurtAndBreak(amount, (entity as CraftLivingEntity).handle, CraftEquipmentSlot.getNMS(slot), force)
    }

    override fun registerTranslationHandler(player: Player, handler: PlayerTranslationHandler) {
        if (players.containsKey(player.uniqueId)) return
        val handler = PlayerPacketHandler((player as CraftPlayer).handle, handler)
        players[player.uniqueId] = handler
        handler.register()
    }

    override fun getTranslationHandler(playerId: UUID): PlayerTranslationHandler? {
        return players[playerId]?.handler
    }

    override fun unregisterTranslationHandler(player: Player) {
        val handler = players.remove(player.uniqueId) ?: return
        handler.unregister()
    }

    override fun resendInventory(player: Player) {
        resendEquipment(player, player)
        val player = (player as CraftPlayer).handle
        player.containerMenu.sendAllDataToRemote()
    }

    override fun resendEquipment(player: Player, entity: LivingEntity) {
        val player = (player as CraftPlayer).handle
        val entity = (entity as CraftLivingEntity).handle
        player.connection.send(ClientboundSetEquipmentPacket(entity.id, listOf(
            NmsPair.of(NmsEquipmentSlot.HEAD, entity.getItemBySlot(NmsEquipmentSlot.HEAD)),
            NmsPair.of(NmsEquipmentSlot.CHEST, entity.getItemBySlot(NmsEquipmentSlot.CHEST)),
            NmsPair.of(NmsEquipmentSlot.LEGS, entity.getItemBySlot(NmsEquipmentSlot.LEGS)),
            NmsPair.of(NmsEquipmentSlot.FEET, entity.getItemBySlot(NmsEquipmentSlot.FEET)),
        )))
    }

    override fun resendSlot(player: Player, slot: Int) {
        val player = (player as CraftPlayer).handle
        player.connection.send(
            ClientboundContainerSetSlotPacket(
                player.inventoryMenu.containerId,
                player.inventoryMenu.incrementStateId(),
                slot,
                player.inventoryMenu.getSlot(slot).item
            )
        )
    }

    override fun resendRecipeBook(player: Player) {
        val player = (player as CraftPlayer).handle
        player.recipeBook.sendInitialRecipeBook(player)
    }

    override fun serializePdc(pdc: PersistentDataContainer): Component
        = PaperAdventure.asAdventure(TextComponentTagVisitor("  ").visit((pdc as CraftPersistentDataContainer).toTagCompound()))

    override fun getStateProperties(block: Block, custom: Map<String, Pair<String, Int>>): Map<String, String> {
        val state = (block as CraftBlock).blockState
        val map = mutableMapOf<String, String>()
        val possibleValues = mutableMapOf<String, Int>()
        for (property in state.block.stateDefinition.properties) {
            @Suppress("UNCHECKED_CAST")
            property as Property<Comparable<Any>>
            @Suppress("TYPE_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
            map[property.name] = state.getOptionalValue(property).map(property::getName).orElse("none")
            possibleValues[property.name] = property.possibleValues.size
        }
        for ((name, pair) in custom) {
            map[name] = pair.first
            possibleValues[name] = pair.second
        }
        return map.toSortedMap(compareByDescending<String> { possibleValues[it] ?: 0 }.thenBy { it })
    }

    override fun handleRecipeBookClick(event: PlayerRecipeBookClickEvent) {
        val serverPlayer = (event.player as CraftPlayer).handle
        val menu = serverPlayer.containerMenu

        if (menu !is AbstractCraftingMenu) return
        val server = MinecraftServer.getServer()
        val recipeName = event.recipe
        val recipeHolder = server.recipeManager
            .byKey(ResourceKey.create(
                Registries.RECIPE, CraftNamespacedKey.toMinecraft(recipeName)
            ))
            .orElse(null) ?: return

        val postPlaceAction = HandlerRecipeBookClick(serverPlayer).handleRebarItemPlacement(
            menu,
            event.isMakeAll,
            recipeHolder,
            serverPlayer.level(),
        )


        val displayRecipes = recipeHolder.value().display()
        event.isCancelled = true
        if (postPlaceAction != PostPlaceAction.PLACE_GHOST_RECIPE || displayRecipes.isEmpty()) return

        PlayerScope(EmptyCoroutineContext, event.player).launch(Dispatchers.Default) {
            val max = displayRecipes.size
            for (i in 0..<max) {
                serverPlayer.connection.send(
                    ClientboundPlaceGhostRecipePacket(
                        serverPlayer.containerMenu.containerId,
                        displayRecipes[i]
                    )
                )
            }
        }
    }

    override fun hasTracker(entity: Entity): Boolean {
        val id = entity.entityId
        return (entity.world as CraftWorld).handle.chunkSource.chunkMap.entityMap.get(id)?.seenBy?.isNotEmpty() ?: false
    }

    override fun createBlockTextureEntity(block: RebarBlock): BlockTextureEntity = BlockTextureEntityImpl(block)

    override fun addSlotChangedListener(key: NamespacedKey, inventoryView: InventoryView, listener: NmsAccessor.SlotListener) {
        val inventoryView = inventoryView as? CraftInventoryView<*, *> ?: return
        inventoryView.handle.addSlotListener(KeyedContainerListener(CraftNamespacedKey.toMinecraft(key), listener))
    }

    override fun isOccluding(block: Block) = (block as CraftBlock).blockState.canOcclude()

    override fun blocksBetween(from: BlockPosition, to: BlockPosition) = BlockPos.betweenClosedStream(
        min(from.x, to.x), min(from.y, to.y), min(from.z, to.z),
        max(from.x, to.x), max(from.y, to.y), max(from.z, to.z)
    ).let {
        val blocks = mutableListOf<Block>()
        for (pos in it) {
            blocks.add(from.world?.getBlockAt(pos.x, pos.y, pos.z) ?: continue)
        }
        blocks
    }

    override fun setFurnaceRecipeCache(block: Block, recipe: NamespacedKey) {
        val block = block as CraftBlock
        val blockEntity = block.level.getBlockEntity(block.position) as? AbstractFurnaceBlockEntity ?: return
        try {
            val currentQuickCheck = furnaceQuickCheckHandle.invoke(blockEntity) as? RecipeManager.CachedCheck<*, *> ?: return
            if (currentQuickCheck is AccessibleCachedCheck<*, *>) {
                currentQuickCheck.lastRecipe = CraftNamespacedKey.toResourceKey(Registries.RECIPE, recipe)
            } else {
                val newQuickCheck = when (blockEntity) {
                    is BlastFurnaceBlockEntity -> AccessibleCachedCheck(RecipeType.BLASTING)
                    is SmokerBlockEntity -> AccessibleCachedCheck(RecipeType.SMOKING)
                    is FurnaceBlockEntity -> AccessibleCachedCheck(RecipeType.SMELTING)
                    else -> return
                }
                newQuickCheck.lastRecipe = CraftNamespacedKey.toResourceKey(Registries.RECIPE, recipe)
                furnaceQuickCheckField.set(blockEntity, newQuickCheck)
            }
        } catch (e: Throwable) {
            Rebar.logger.severe("Failed to set furnace recipe cache: ${e.message}")
            e.printStackTrace()
        }
    }

    override fun createItemStack(input: String): ItemStack {
        var input = input
        var idEnd = input.indexOf('[')
        if (idEnd == -1) idEnd = input.length

        val typeString = input.substring(0, idEnd)
        val data = input.substring(idEnd)
        val type = ItemTypeWrapper(NamespacedKey.fromString(typeString) ?: throw IllegalArgumentException("Could not find item $typeString"))
        if (type is ItemTypeWrapper.Rebar) {
            input = "minecraft:air$data"
        }

        try {
            val reader = if (data.isBlank()) null else StringReader(input)
            val itemInput = if (data.isBlank()) null else ItemParser(CraftRegistry.getMinecraftRegistry()).parse(reader!!);
            if (reader != null && reader.canRead()) {
                throw IllegalArgumentException("Trailing input found when parsing ItemStack: " + reader.remaining);
            } else {
                val stack = type.createItemStack()
                val nmsStack = (stack as CraftItemStack).handle
                itemInput?.let { nmsStack.applyComponents(it.components) }
                return CraftItemStack.asBukkitMirror(nmsStack)
            }
        } catch (ex: CommandSyntaxException) {
            throw IllegalArgumentException("Could not parse ItemStack: $input", ex);
        }
    }

    override fun setChanged(inventory: Inventory) {
        val inventory = inventory as CraftInventory
        inventory.inventory.setChanged()
    }

    override fun simulateInteract(player: Player, itemStack: ItemStack, hand: EquipmentSlot, block: Block?, blockFace: BlockFace?) {
        val nmsPlayer = (player as CraftPlayer).handle
        val level = nmsPlayer.level()
        val nmsStack = (itemStack as CraftItemStack).handle
        val nmsHand = CraftEquipmentSlot.getHand(hand)
        if (block == null || blockFace == null) {
            nmsPlayer.gameMode.useItem(nmsPlayer, level, nmsStack, nmsHand)
        } else {
            val nmsPos = (block as CraftBlock).position
            val nmsDirection = CraftBlock.blockFaceToNotch(blockFace) ?: throw IllegalArgumentException("Invalid block face $blockFace")
            val nmsLoc = Vec3.atCenterOf(nmsPos).add(nmsDirection.unitVec3.scale(0.5))
            nmsPlayer.gameMode.useItemOn(nmsPlayer, level, nmsStack, nmsHand, BlockHitResult(nmsLoc, nmsDirection, nmsPos, false))
        }
    }

    fun getBukkitType(nmsType: NmsDataComponentType<*>): PaperDataComponentType<*, *>? {
        val bukkitType = PaperDataComponentType.minecraftToBukkit(nmsType) as? PaperDataComponentType<*, *>
        return if (bukkitType !is PaperDataComponentType.Unimplemented<*, *>) bukkitType else null
    }

    override fun getOverriddenTypes(itemStack: ItemStack): List<DataComponentType> {
        val schema = RebarItemSchema.fromStack(itemStack)
        val nmsStack = (itemStack as CraftItemStack).handle
        if (schema != null) {
            val template = schema.getOriginalTemplate()
            val nmsTemplate = (template as CraftItemStack).handle
            val types = mutableListOf<DataComponentType>()
            for (type in nmsTemplate.components.keySet()) {
                if (nmsTemplate.get(type) != nmsStack.get(type)) {
                    types.add(getBukkitType(type) ?: continue)
                }
            }
            return types
        }
        return nmsStack.componentsPatch.map.keys.mapNotNull(::getBukkitType)
    }

    fun <T: Any, NMS: Any> componentMatches(itemStack: NmsItemStack, type: PaperDataComponentType.ValuedImpl<T, NMS>, value: Any?): Boolean {
        val nmsType = PaperDataComponentType.bukkitToMinecraft<NMS>(type)
        val nmsValue = itemStack.get(nmsType)
        if (nmsValue == value) {
            return true
        } else if (value == null || nmsValue == null) {
            return false
        }

        val adaptedValue = type.converter.fromVanilla(nmsValue)
        return adaptedValue == value
    }

    fun componentMatches(itemStack: NmsItemStack, type: PaperDataComponentType.NonValuedImpl<*, *>, hasValue: Boolean): Boolean {
        val nmsType = PaperDataComponentType.bukkitToMinecraft<Unit>(type)
        return itemStack.has(nmsType) == hasValue
    }

    fun <T: Any, NMS: Any> convertNmsValue(type: PaperDataComponentType<T, NMS>, nmsValue: Any): T {
        @Suppress("UNCHECKED_CAST")
        return type.converter.fromVanilla(nmsValue as NMS)
    }

    override fun overriddenComponents(itemStack: ItemStack, exact: Boolean): Map<DataComponentType, Any?> {
        val nmsComponents = mutableMapOf<NmsDataComponentType<*>, Any?>()
        val schema = RebarItemSchema.fromStack(itemStack)
        val nmsStack = (itemStack as CraftItemStack).handle
        if (schema != null && !exact) {
            val template = schema.getOriginalTemplate()
            val nmsTemplate = (template as CraftItemStack).handle
            for (type in nmsTemplate.components.keySet()) {
                val realValue = nmsStack.get(type)
                if (nmsTemplate.get(type) != realValue) {
                    nmsComponents[type] = realValue
                }
            }
        } else {
            for ((type, value) in nmsStack.componentsPatch.map) {
                nmsComponents[type] = value
            }
        }

        val components = mutableMapOf<DataComponentType, Any?>()
        for (component in nmsComponents) {
            val bukkitType = getBukkitType(component.key) ?: continue
            val bukkitValue = component.value?.let { convertNmsValue(bukkitType, it) }
            components[bukkitType] = bukkitValue
        }
        return components
    }

    override fun hasDefaultComponents(itemStack: ItemStack, components: Set<DataComponentType>): Boolean {
        val schema = RebarItemSchema.fromStack(itemStack)
        val nmsStack = (itemStack as CraftItemStack).handle
        if (schema != null) {
            val template = schema.getOriginalTemplate()
            val nmsTemplate = (template as CraftItemStack).handle
            for (type in components) {
                val nmsType = PaperDataComponentType.bukkitToMinecraft<Any>(type)
                if (nmsTemplate.get(nmsType) != nmsStack.get(nmsType)) {
                    return false
                }
            }
            return true
        }
        return components.none {
            val nmsType = PaperDataComponentType.bukkitToMinecraft<Any>(it)
            nmsStack.hasNonDefault(nmsType)
        }
    }

    override fun isDefaultComponents(itemStack: ItemStack): Boolean {
        val schema = RebarItemSchema.fromStack(itemStack)
        val nmsStack = (itemStack as CraftItemStack).handle
        if (schema != null) {
            val template = schema.getOriginalTemplate()
            val nmsTemplate = (template as CraftItemStack).handle
            for (type in nmsTemplate.components.keySet()) {
                if (nmsTemplate.get(type) != nmsStack.get(type)) {
                    return false
                }
            }
            return true
        }
        return nmsStack.componentsPatch.size() == 0
    }

    override fun componentsMatch(itemStack: ItemStack, components: Map<DataComponentType, Any?>): Boolean {
        val nmsStack = (itemStack as CraftItemStack).handle
        for (component in components) {
            val type = component.key
            val value = component.value
            val matches = when (type) {
                is PaperDataComponentType.NonValuedImpl<*, *> -> componentMatches(nmsStack, type, value != null)
                is PaperDataComponentType.ValuedImpl<*, *> -> componentMatches(nmsStack, type, value)
                else -> true // should be unreachable
            }
            if (!matches) {
                return false
            }
        }
        return true
    }

    override fun componentsEqual(itemStack: ItemStack, components: Map<DataComponentType, Any?>): Boolean {
        val nmsStack = (itemStack as CraftItemStack).handle
        var patchSize = 0
        for (type in nmsStack.componentsPatch.map.keys) {
            if (getBukkitType(type) != null) {
                patchSize++
            }
        }

        if (patchSize != components.size) {
            return false
        }
        return componentsMatch(itemStack, components)
    }

    override fun getRandomItems(world: World, contextSet: NamespacedKey, lootTable: LootTable, optionalRandomLootSeed: Long?, lootContext: LootTableResultBuilder): Collection<ItemStack> {
        val contextParamSet = BuiltInRegistries.CONTEXT_KEY_SET.getValue(CraftNamespacedKey.toMinecraft(contextSet)) ?: throw IllegalArgumentException("Invalid context set $contextSet")
        val nmsTable = (lootTable as CraftLootTable).handle
        val lootParams = LootParams.Builder((world as CraftWorld).handle)
            .withOptionalParameter(LootContextParams.THIS_ENTITY, lootContext.thisEntity?.let { (it as CraftEntity).handle })
            .withOptionalParameter(LootContextParams.INTERACTING_ENTITY, lootContext.interactingEntity?.let { (it as CraftEntity).handle })
            .withOptionalParameter(LootContextParams.TARGET_ENTITY, lootContext.targetEntity?.let { (it as CraftEntity).handle })
            .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, lootContext.lastDamagePlayer?.let { (it as CraftPlayer).handle })
            .withOptionalParameter(LootContextParams.DAMAGE_SOURCE, lootContext.damageSource?.let { (it as CraftDamageSource).handle })
            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, lootContext.attackingEntity?.let { (it as CraftEntity).handle })
            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, lootContext.directAttackingEntity?.let { (it as CraftEntity).handle })
            .withOptionalParameter(LootContextParams.ORIGIN, lootContext.origin?.let { Vec3(it.x, it.y, it.z) })
            .withOptionalParameter(LootContextParams.BLOCK_STATE, lootContext.blockData?.let { (it as CraftBlockData).state })
            .withOptionalParameter(LootContextParams.BLOCK_ENTITY, lootContext.blockState?.let { (it as? CraftBlockEntityState<*>)?.blockEntity })
            .withOptionalParameter(LootContextParams.TOOL, lootContext.tool?.let { (it as CraftItemStack).handle })
            .withOptionalParameter(LootContextParams.EXPLOSION_RADIUS, lootContext.explosionRadius)
            .create(contextParamSet)
        return if (optionalRandomLootSeed != null) {
            nmsTable.getRandomItems(lootParams, optionalRandomLootSeed)
        } else {
            nmsTable.getRandomItems(lootParams)
        }.map(CraftItemStack::asBukkitMirror)
    }

    override fun hasNeighborRedstoneSignal(world: World, x: Int, y: Int, z: Int): Boolean {
        return (world as CraftWorld).handle.hasNeighborSignal(BlockPos(x, y, z))
    }

    override fun targetSelectorToFunction(selector: String): Function<CommandSender, List<Entity>> {
        val reader = StringReader(selector)
        val parsed = try {
            EntityArgument.entities().parse(reader, true, true)
        } catch (e: CommandSyntaxException) {
            throw IllegalArgumentException("Could not parse selector: $selector", e)
        }
        require(!reader.canRead()) { "Spurious trailing data in selector: $selector" }
        return { sender -> parsed.findEntities(VanillaCommandWrapper.getListener(sender)).map { it.bukkitEntity } }
    }

    override fun isRainingAt(position: BlockPosition): Boolean {
        val nmsWorld = (position.world as CraftWorld).handle
        return nmsWorld.isRainingAt(BlockPos(position.x, position.y, position.z))
    }
}
