@file:Suppress("UnstableApiUsage")

package io.github.pylonmc.rebar

import io.github.pylonmc.rebar.addon.RebarAddon
import io.github.pylonmc.rebar.async.BukkitMainThreadDispatcher
import io.github.pylonmc.rebar.async.ChunkScope
import io.github.pylonmc.rebar.async.PlayerScope
import io.github.pylonmc.rebar.block.*
import io.github.pylonmc.rebar.block.interfaces.*
import io.github.pylonmc.rebar.command.ROOT_COMMAND
import io.github.pylonmc.rebar.command.ROOT_COMMAND_RE_ALIAS
import io.github.pylonmc.rebar.config.ConfigSection
import io.github.pylonmc.rebar.config.RebarConfig
import io.github.pylonmc.rebar.config.adapter.ConfigAdapter
import io.github.pylonmc.rebar.content.cargo.CargoDuct
import io.github.pylonmc.rebar.content.debug.DebugWaxedWeatheredCutCopperStairs
import io.github.pylonmc.rebar.content.fluid.*
import io.github.pylonmc.rebar.content.guide.RebarGuide
import io.github.pylonmc.rebar.culling.BlockCullingEngine
import io.github.pylonmc.rebar.electricity.WireConnectionService
import io.github.pylonmc.rebar.electricity.WireEntity
import io.github.pylonmc.rebar.electricity.nodes.ElectricPortEntity
import io.github.pylonmc.rebar.entity.ConfettiCreeperListener
import io.github.pylonmc.rebar.entity.EntityListener
import io.github.pylonmc.rebar.entity.EntityStorage
import io.github.pylonmc.rebar.entity.RebarEntity
import io.github.pylonmc.rebar.entity.interfaces.*
import io.github.pylonmc.rebar.event.RebarConfigurableRecipesLoadedEvent
import io.github.pylonmc.rebar.fluid.placement.FluidPipePlacementService
import io.github.pylonmc.rebar.guide.pages.base.PagedGuidePage
import io.github.pylonmc.rebar.guide.pages.base.TabbedGuidePage
import io.github.pylonmc.rebar.i18n.CreativeActionTranslationHandler
import io.github.pylonmc.rebar.i18n.RebarTranslator
import io.github.pylonmc.rebar.integration.WailaPlaceholders
import io.github.pylonmc.rebar.item.RebarInventoryTicker
import io.github.pylonmc.rebar.item.RebarItem
import io.github.pylonmc.rebar.item.RebarItemListener
import io.github.pylonmc.rebar.item.interfaces.*
import io.github.pylonmc.rebar.item.research.Research
import io.github.pylonmc.rebar.item.research.ResearchPlaceholders
import io.github.pylonmc.rebar.logistics.CargoRoutes
import io.github.pylonmc.rebar.metrics.RebarMetrics
import io.github.pylonmc.rebar.recipe.ConfigurableRecipeType
import io.github.pylonmc.rebar.recipe.RecipeType
import io.github.pylonmc.rebar.recipe.logic.RebarRecipeListener
import io.github.pylonmc.rebar.recipe.logic.RecipeCompletion
import io.github.pylonmc.rebar.registry.RebarRegistry
import io.github.pylonmc.rebar.registry.tag.AppendableTag
import io.github.pylonmc.rebar.registry.tag.RebarBlockTag
import io.github.pylonmc.rebar.registry.tag.RebarFluidTag
import io.github.pylonmc.rebar.registry.tag.RebarItemTag
import io.github.pylonmc.rebar.util.delayTicks
import io.github.pylonmc.rebar.util.gui.unit.UnitFormat
import io.github.pylonmc.rebar.util.mergeResource
import io.github.pylonmc.rebar.waila.Waila
import io.github.pylonmc.rebar.world.WorldStorage
import io.papermc.paper.ServerBuildInfo
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.bukkit.*
import org.bukkit.entity.BlockDisplay
import org.bukkit.entity.FallingBlock
import org.bukkit.entity.Interaction
import org.bukkit.entity.ItemDisplay
import org.bukkit.permissions.Permission
import org.bukkit.permissions.PermissionDefault
import org.bukkit.plugin.java.JavaPlugin
import org.jetbrains.annotations.ApiStatus
import xyz.xenondevs.invui.InvUI
import xyz.xenondevs.invui.i18n.Languages
import java.util.*
import kotlin.io.path.*
import kotlin.jvm.java

/**
 * The one and only Rebar plugin!
 */
object Rebar : JavaPlugin(), RebarAddon {

    var loading: Boolean = true
        private set

    /**
     * Ticks once per tick
     */
    @get:JvmSynthetic
    @get:ApiStatus.Internal
    val mainThreadDispatcher by lazy { BukkitMainThreadDispatcher(this, 1) }

    /**
     * By default, dispatches on the main thread
     */
    @get:JvmSynthetic
    @get:ApiStatus.Internal
    val scope by lazy { CoroutineScope(SupervisorJob() + mainThreadDispatcher) }

    override fun onEnable() {
        val start = System.currentTimeMillis()

        val expectedVersion = pluginMeta.apiVersion
        val actualVersion = ServerBuildInfo.buildInfo().minecraftVersionId()

        val expectedVersionParts = (expectedVersion ?: "").split(".").mapNotNull { it.toIntOrNull() }.dropLastWhile { it == 0 }
        val actualVersionParts = actualVersion.split(".").mapNotNull { it.toIntOrNull() }.dropLastWhile { it == 0 }

        if (expectedVersionParts != actualVersionParts) {
            logger.severe("!!!!!!!!!!!!!!!!!!!! WARNING !!!!!!!!!!!!!!!!!!!!")
            logger.severe("You are running Rebar on Minecraft version $actualVersion")
            logger.severe("This build of Rebar expects Minecraft version $expectedVersion")
            logger.severe("Please see https://github.com/pylonmc/rebar/releases for available Rebar versions")
            try {
                if (RebarConfig.BYPASS_VERSION_CHECK) {
                    logger.severe("Bypass version set to true in config; proceeding anyway")
                } else {
                    logger.severe("Rebar will refuse to start")
                    logger.severe("You can attempt to start anyway by setting bypass-version-check to true in the config")
                }
            } catch (e: Exception){
                throw RuntimeException("Error while getting value of bypass-version-check", e)
            }
            logger.severe("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!")
            if (!RebarConfig.BYPASS_VERSION_CHECK) {
                throw RuntimeException("The server is running $actualVersion but Rebar expected $expectedVersion")
            }
        }

        InvUI.getInstance().setPlugin(this)
        Languages.getInstance().enableServerSideTranslations(false) // we do our own

        val pm = Bukkit.getPluginManager()
        pm.registerEvents(RebarTranslator, this)
        pm.registerEvents(RebarAddon, this)

        @Suppress("UnusedExpression")
        RebarMetrics // initialize metrics by referencing it

        // Anything that listens for addon registration must be above this line
        registerWithRebar()

        pm.registerEvents(ChunkScope, this)
        pm.registerEvents(PlayerScope, this)

        pm.registerEvents(EntityStorage, this)
        pm.registerEvents(BlockStorage, this)
        pm.registerEvents(MultiblockCache, this)
        pm.registerEvents(WorldStorage, this)

        pm.registerEvents(RebarItemListener, this)
        pm.registerEvents(RebarRecipeListener, this)
        pm.registerEvents(RecipeCompletion, this)
        pm.registerEvents(CreativeActionTranslationHandler, this)
        pm.registerEvents(Research, this)

        pm.registerEvents(EntityListener, this)
        BlockListener.register(this)

        pm.registerEvents(RebarGuide, this)
        pm.registerEvents(PagedGuidePage, this)
        pm.registerEvents(TabbedGuidePage, this)

        pm.registerEvents(FluidPipePlacementService, this)
        pm.registerEvents(WireConnectionService, this)

        pm.registerEvents(CargoRoutes, this)
        pm.registerEvents(CargoDuct, this)

        ConfettiCreeperListener.register(this)

        // Rebar Blocks
        pm.registerEvents(CargoRebarBlock, this)
        pm.registerEvents(DirectionalRebarBlock, this)
        pm.registerEvents(ElectricRebarBlock, this)
        pm.registerEvents(EntityHolderRebarBlock, this)
        pm.registerEvents(FluidBufferRebarBlock, this)
        pm.registerEvents(FluidTankRebarBlock, this)
        pm.registerEvents(GhostBlockHolderRebarBlock, this)
        pm.registerEvents(GuiRebarBlock, this)
        pm.registerEvents(LogisticRebarBlock, this)
        pm.registerEvents(ProcessorRebarBlock, this)
        pm.registerEvents(RecipeProcessorRebarBlock, this)
        pm.registerEvents(SimpleRebarMultiblock, this)
        pm.registerEvents(TickingRebarBlock, this)
        pm.registerEvents(VirtualInventoryRebarBlock, this)
        pm.registerEvents(FallingRebarBlockHandler, this)
        BeaconRebarBlockHandler.register(this, RebarRegistry.BLOCKS, BeaconRebarBlockHandler::class.java)
        BedRebarBlockHandler.register(this, RebarRegistry.BLOCKS, BedRebarBlockHandler::class.java)
        BellRebarBlockHandler.register(this, RebarRegistry.BLOCKS, BellRebarBlockHandler::class.java)
        BrewingStandRebarBlockHandler.register(this, RebarRegistry.BLOCKS, BrewingStandRebarBlockHandler::class.java)
        CampfireRebarBlockHandler.register(this, RebarRegistry.BLOCKS, CampfireRebarBlockHandler::class.java)
        CargoRebarBlockHandler.register(this, RebarRegistry.BLOCKS, CargoRebarBlockHandler::class.java)
        CauldronRebarBlockHandler.register(this, RebarRegistry.BLOCKS, CauldronRebarBlockHandler::class.java)
        ComposterRebarBlockHandler.register(this, RebarRegistry.BLOCKS, ComposterRebarBlockHandler::class.java)
        CopperRebarBlockHandler.register(this, RebarRegistry.BLOCKS, CopperRebarBlockHandler::class.java)
        CrafterRebarBlockHandler.register(this, RebarRegistry.BLOCKS, CrafterRebarBlockHandler::class.java)
        DispenserRebarBlockHandler.register(this, RebarRegistry.BLOCKS, DispenserRebarBlockHandler::class.java)
        EnchantingTableRebarBlockHandler.register(this, RebarRegistry.BLOCKS, EnchantingTableRebarBlockHandler::class.java)
        EntityChangeRebarBlockHandler.register(this, RebarRegistry.BLOCKS, EntityChangeRebarBlockHandler::class.java)
        EntityConstructRebarBlockHandler.register(this, RebarRegistry.BLOCKS, EntityConstructRebarBlockHandler::class.java)
        FireRebarBlockHandler.register(this, RebarRegistry.BLOCKS, FireRebarBlockHandler::class.java)
        FlowerPotRebarBlockHandler.register(this, RebarRegistry.BLOCKS, FlowerPotRebarBlockHandler::class.java)
        FurnaceRebarBlockHandler.register(this, RebarRegistry.BLOCKS, FurnaceRebarBlockHandler::class.java)
        GrowRebarBlockHandler.register(this, RebarRegistry.BLOCKS, GrowRebarBlockHandler::class.java)
        HopperRebarBlockHandler.register(this, RebarRegistry.BLOCKS, HopperRebarBlockHandler::class.java)
        InteractRebarBlockHandler.register(this, RebarRegistry.BLOCKS, InteractRebarBlockHandler::class.java)
        JobRebarBlockHandler.register(this, RebarRegistry.BLOCKS, JobRebarBlockHandler::class.java)
        JumpRebarBlockHandler.register(this, RebarRegistry.BLOCKS, JumpRebarBlockHandler::class.java)
        LeafRebarBlockHandler.register(this, RebarRegistry.BLOCKS, LeafRebarBlockHandler::class.java)
        LecternRebarBlockHandler.register(this, RebarRegistry.BLOCKS, LecternRebarBlockHandler::class.java)
        LootDispenserRebarBlockHandler.register(this, RebarRegistry.BLOCKS, LootDispenserRebarBlockHandler::class.java)
        NoteRebarBlockHandler.register(this, RebarRegistry.BLOCKS, NoteRebarBlockHandler::class.java)
        PistonRebarBlockHandler.register(this, RebarRegistry.BLOCKS, PistonRebarBlockHandler::class.java)
        RedstoneRebarBlockHandler.register(this, RebarRegistry.BLOCKS, RedstoneRebarBlockHandler::class.java)
        ShearRebarBlockHandler.register(this, RebarRegistry.BLOCKS, ShearRebarBlockHandler::class.java)
        SignRebarBlockHandler.register(this, RebarRegistry.BLOCKS, SignRebarBlockHandler::class.java)
        SneakRebarBlockHandler.register(this, RebarRegistry.BLOCKS, SneakRebarBlockHandler::class.java)
        SpongeRebarBlockHandler.register(this, RebarRegistry.BLOCKS, SpongeRebarBlockHandler::class.java)
        StructureGrowRebarBlockHandler.register(this, RebarRegistry.BLOCKS, StructureGrowRebarBlockHandler::class.java)
        TargetRebarBlockHandler.register(this, RebarRegistry.BLOCKS, TargetRebarBlockHandler::class.java)
        TNTRebarBlockHandler.register(this, RebarRegistry.BLOCKS, TNTRebarBlockHandler::class.java)
        UnloadRebarBlockHandler.register(this, RebarRegistry.BLOCKS, UnloadRebarBlockHandler::class.java)
        VanillaInventoryRebarBlockHandler.register(this, RebarRegistry.BLOCKS, VanillaInventoryRebarBlockHandler::class.java)
        VaultRebarBlockHandler.register(this, RebarRegistry.BLOCKS, VaultRebarBlockHandler::class.java)

        // Rebar Items
        AnvilUseRebarItemHandler.register(this, RebarRegistry.ITEMS, AnvilUseRebarItemHandler::class.java)
        ArrowRebarItemHandler.register(this, RebarRegistry.ITEMS, ArrowRebarItemHandler::class.java)
        BlockBreakRebarItemHandler.register(this, RebarRegistry.ITEMS, BlockBreakRebarItemHandler::class.java)
        BlockInteractRebarItemHandler.register(this, RebarRegistry.ITEMS, BlockInteractRebarItemHandler::class.java)
        BottleRebarItemHandler.register(this, RebarRegistry.ITEMS, BottleRebarItemHandler::class.java)
        BowRebarItemHandler.register(this, RebarRegistry.ITEMS, BowRebarItemHandler::class.java)
        BrewingStandFuelRebarItemHandler.register(this, RebarRegistry.ITEMS, BrewingStandFuelRebarItemHandler::class.java)
        BucketRebarItemHandler.register(this, RebarRegistry.ITEMS, BucketRebarItemHandler::class.java)
        ConsumeRebarItemHandler.register(this, RebarRegistry.ITEMS, ConsumeRebarItemHandler::class.java)
        DispenseRebarItemHandler.register(this, RebarRegistry.ITEMS, DispenseRebarItemHandler::class.java)
        DropRebarItemHandler.register(this, RebarRegistry.ITEMS, DropRebarItemHandler::class.java)
        DurabilityRebarItemHandler.register(this, RebarRegistry.ITEMS, DurabilityRebarItemHandler::class.java)
        EntityAttackRebarItemHandler.register(this, RebarRegistry.ITEMS, EntityAttackRebarItemHandler::class.java)
        EntityInteractRebarItemHandler.register(this, RebarRegistry.ITEMS, EntityInteractRebarItemHandler::class.java)
        FurnaceBurnRebarItemHandler.register(this, RebarRegistry.ITEMS, FurnaceBurnRebarItemHandler::class.java)
        InteractRebarItemHandler.register(this, RebarRegistry.ITEMS, InteractRebarItemHandler::class.java)
        JoinRebarItemHandler.register(this, RebarRegistry.ITEMS, JoinRebarItemHandler::class.java)
        LingeringPotionRebarItemHandler.register(this, RebarRegistry.ITEMS, LingeringPotionRebarItemHandler::class.java)
        PickupRebarItemHandler.register(this, RebarRegistry.ITEMS, PickupRebarItemHandler::class.java)
        ProjectileRebarItemHandler.register(this, RebarRegistry.ITEMS, ProjectileRebarItemHandler::class.java)
        SplashPotionRebarItemHandler.register(this, RebarRegistry.ITEMS, SplashPotionRebarItemHandler::class.java)

        // Rebar Entities
        pm.registerEvents(TickingRebarEntity, this)
        pm.registerEvents(InteractableRebarItemDisplay, this)
        BatRebarEntityHandler.register(this, RebarRegistry.ENTITIES, BatRebarEntityHandler::class.java)
        BreakDoorRebarEntityHandler.register(this, RebarRegistry.ENTITIES, BreakDoorRebarEntityHandler::class.java)
        BreedRebarEntityHandler.register(this, RebarRegistry.ENTITIES, BreedRebarEntityHandler::class.java)
        CombustRebarEntityHandler.register(this, RebarRegistry.ENTITIES, CombustRebarEntityHandler::class.java)
        CreeperRebarEntityHandler.register(this, RebarRegistry.ENTITIES, CreeperRebarEntityHandler::class.java)
        DamageRebarEntityHandler.register(this, RebarRegistry.ENTITIES, DamageRebarEntityHandler::class.java)
        DeathRebarEntityHandler.register(this, RebarRegistry.ENTITIES, DeathRebarEntityHandler::class.java)
        DragonFireballRebarEntityHandler.register(this, RebarRegistry.ENTITIES, DragonFireballRebarEntityHandler::class.java)
        DyeRebarEntityHandler.register(this, RebarRegistry.ENTITIES, DyeRebarEntityHandler::class.java)
        EnderDragonRebarEntityHandler.register(this, RebarRegistry.ENTITIES, EnderDragonRebarEntityHandler::class.java)
        EndermanRebarEntityHandler.register(this, RebarRegistry.ENTITIES, EndermanRebarEntityHandler::class.java)
        ExperienceOrbRebarEntityHandler.register(this, RebarRegistry.ENTITIES, ExperienceOrbRebarEntityHandler::class.java)
        ExplosiveRebarEntityHandler.register(this, RebarRegistry.ENTITIES, ExplosiveRebarEntityHandler::class.java)
        FireworkRebarEntityHandler.register(this, RebarRegistry.ENTITIES, FireworkRebarEntityHandler::class.java)
        InteractRebarEntityHandler.register(this, RebarRegistry.ENTITIES, InteractRebarEntityHandler::class.java)
        ItemRebarEntityHandler.register(this, RebarRegistry.ENTITIES, ItemRebarEntityHandler::class.java)
        LeashRebarEntityHandler.register(this, RebarRegistry.ENTITIES, LeashRebarEntityHandler::class.java)
        MountRebarEntityHandler.register(this, RebarRegistry.ENTITIES, MountRebarEntityHandler::class.java)
        MoveRebarEntityHandler.register(this, RebarRegistry.ENTITIES, MoveRebarEntityHandler::class.java)
        PassengerRebarEntityHandler.register(this, RebarRegistry.ENTITIES, PassengerRebarEntityHandler::class.java)
        PathfindRebarEntityHandler.register(this, RebarRegistry.ENTITIES, PathfindRebarEntityHandler::class.java)
        PiglinRebarEntityHandler.register(this, RebarRegistry.ENTITIES, PiglinRebarEntityHandler::class.java)
        ProjectileRebarEntityHandler.register(this, RebarRegistry.ENTITIES, ProjectileRebarEntityHandler::class.java)
        RemoveRebarEntityHandler.register(this, RebarRegistry.ENTITIES, RemoveRebarEntityHandler::class.java)
        ResurrectRebarEntityHandler.register(this, RebarRegistry.ENTITIES, ResurrectRebarEntityHandler::class.java)
        SlimeRebarEntityHandler.register(this, RebarRegistry.ENTITIES, SlimeRebarEntityHandler::class.java)
        SpellcasterRebarEntityHandler.register(this, RebarRegistry.ENTITIES, SpellcasterRebarEntityHandler::class.java)
        TameRebarEntityHandler.register(this, RebarRegistry.ENTITIES, TameRebarEntityHandler::class.java)
        TargetEntityRebarEntityHandler.register(this, RebarRegistry.ENTITIES, TargetEntityRebarEntityHandler::class.java)
        TurtleRebarEntityHandler.register(this, RebarRegistry.ENTITIES, TurtleRebarEntityHandler::class.java)
        UnloadRebarEntityHandler.register(this, RebarRegistry.ENTITIES, UnloadRebarEntityHandler::class.java)
        VillagerRebarEntityHandler.register(this, RebarRegistry.ENTITIES, VillagerRebarEntityHandler::class.java)
        WitchRebarEntityHandler.register(this, RebarRegistry.ENTITIES, WitchRebarEntityHandler::class.java)
        ZombifiedPiglinRebarEntityHandler.register(this, RebarRegistry.ENTITIES, ZombifiedPiglinRebarEntityHandler::class.java)

        Bukkit.getScheduler().runTaskTimer(this, RebarInventoryTicker(), 0, RebarConfig.INVENTORY_TICKER_BASE_RATE)

        if (RebarConfig.WailaConfig.ENABLED) {
            pm.registerEvents(Waila, this)
            if (pm.getPlugin("PlaceholderAPI") != null) {
                WailaPlaceholders.register()
                ResearchPlaceholders.register()
            }
        }

        if (RebarConfig.BlockTextureConfig.ENABLED) {
            pm.registerEvents(BlockCullingEngine, this)
            BlockCullingEngine.invalidateOccludingCacheJob.start()
            BlockCullingEngine.syncCullingJob.start()
        }

        Bukkit.getScheduler().runTaskTimer(
            this,
            MultiblockCache.MultiblockChecker,
            MultiblockCache.MultiblockChecker.INTERVAL_TICKS,
            MultiblockCache.MultiblockChecker.INTERVAL_TICKS
        )

        addDefaultPermission("rebar.command.guide")
        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) {
            it.registrar().register(ROOT_COMMAND)
            it.registrar().register(ROOT_COMMAND_RE_ALIAS)
        }

        RebarItem.register<DebugWaxedWeatheredCutCopperStairs>(DebugWaxedWeatheredCutCopperStairs.STACK)
        RebarGuide.hideItem(DebugWaxedWeatheredCutCopperStairs.KEY)

        RebarItem.register<PhantomBlock.ErrorItem>(PhantomBlock.ErrorItem.STACK)
        RebarGuide.hideItem(PhantomBlock.ErrorItem.KEY)

        RebarItem.register<RebarGuide>(RebarGuide.STACK)
        RebarGuide.hideItem(RebarGuide.KEY)

        RebarEntity.register<Interaction, GhostBlockHolderRebarBlock.GhostBlockHitbox>(
            GhostBlockHolderRebarBlock.GhostBlockHitbox.KEY
        )

        RebarEntity.register<BlockDisplay, GhostBlockHolderRebarBlock.VanillaGhostBlock>(
            GhostBlockHolderRebarBlock.VanillaGhostBlock.KEY
        )

        RebarEntity.register<ItemDisplay, GhostBlockHolderRebarBlock.RebarGhostBlock>(
            GhostBlockHolderRebarBlock.RebarGhostBlock.KEY
        )

        RebarEntity.register<ItemDisplay, FluidEndpointDisplay>(FluidEndpointDisplay.KEY)
        RebarEntity.register<ItemDisplay, FluidIntersectionDisplay>(FluidIntersectionDisplay.KEY)
        RebarEntity.register<ItemDisplay, FluidPipeDisplay>(FluidPipeDisplay.KEY)

        RebarBlock.register<FluidSectionMarker>(Material.STRUCTURE_VOID, FluidSectionMarker.KEY)
        RebarBlock.register<FluidIntersectionMarker>(Material.STRUCTURE_VOID, FluidIntersectionMarker.KEY)

        RebarEntity.register<FallingBlock, FallingRebarBlockHandler.RebarFallingBlockEntity>(FallingRebarBlockHandler.KEY)

        RebarEntity.register<ItemDisplay, ElectricPortEntity>(ElectricPortEntity.KEY)
        RebarEntity.register<ItemDisplay, WireEntity>(WireEntity.KEY)

        RecipeType.addVanillaRecipes()

        UnitFormat.Renderer.register()

        scope.launch(mainThreadDispatcher) {
            delayTicks(1)
            validateItems()
            loadTags()
            loadRecipes()
            loadResearches()
            loading = false
        }

        val end = System.currentTimeMillis()
        logger.info("Loaded in ${(end - start) / 1000.0}s")
    }

    private fun validateItems() {
        for (itemSchema in RebarRegistry.ITEMS) {
            // pre-merge configs and check for constructor errors
            itemSchema.createNewRebarItem()
        }
    }

    private fun loadRecipes() {
        val start = System.currentTimeMillis()

        logger.info("Loading recipes...")
        for (type in RebarRegistry.RECIPE_TYPES) {
            if (type !is ConfigurableRecipeType) continue
            for (addon in RebarRegistry.ADDONS) {
                val config = ConfigSection.fromResource(addon.javaPlugin, type.filePath) ?: continue
                type.loadFromConfig(config)
            }
        }

        val recipesDir = dataPath.resolve("recipes")
        if (recipesDir.exists()) {
            for (recipeDir in recipesDir.listDirectoryEntries()) {
                if (!recipeDir.isDirectory()) continue
                val namespace = recipeDir.nameWithoutExtension
                for (recipePath in recipeDir.listDirectoryEntries()) {
                    if (!recipePath.isRegularFile() || recipePath.extension != "yml" || recipePath.extension != "yaml") continue
                    val key = NamespacedKey(namespace, recipePath.nameWithoutExtension)
                    val type = RebarRegistry.RECIPE_TYPES[key] as? ConfigurableRecipeType ?: continue
                    type.loadFromConfig(ConfigSection.fromOrThrow(recipePath))
                }
            }
        }

        RecipeType.processRecipeQueue()
        val end = System.currentTimeMillis()
        logger.info("Loaded recipes in ${(end - start) / 1000.0}s")
        RebarConfigurableRecipesLoadedEvent().callEvent()
    }

    private fun loadResearches() {
        logger.info("Loading researches...")
        val start = System.currentTimeMillis()

        for (addon in RebarRegistry.ADDONS) {
            mergeResource(addon, Rebar, "researches.yml", "researches/${addon.key.namespace}.yml", false)
        }

        val researchDir = dataPath.resolve("researches")
        if (researchDir.exists()) {
            for (namespaceDir in researchDir.listDirectoryEntries()) {
                val namespace = namespaceDir.nameWithoutExtension

                if (!namespaceDir.isRegularFile()) continue

                val mainResearchConfig = ConfigSection.fromOrThrow(namespaceDir)
                for (key in mainResearchConfig.keys) {
                    val nsKey = NamespacedKey(namespace, key)
                    val section = mainResearchConfig.getSection(key) ?: continue

                    Research.loadFromConfig(section, nsKey)?.register()
                }
            }
        }

        val end = System.currentTimeMillis()
        logger.info("Loaded researches in ${(end - start) / 1000.0}s")
    }

    private inline fun <T : Keyed> loadTag(registry: RebarRegistry<Tag<T>>, config: ConfigSection, tagCons: (NamespacedKey, Set<T>) -> AppendableTag<T>) {
        for (key in config.keys) {
            val nsKey = ConfigAdapter.NAMESPACED_KEY.convert(key)
            if (nsKey.namespace == "minecraft") {
                throw IllegalArgumentException("Cannot create a tag in the Minecraft namespace")
            }
            val tag = if (nsKey in registry) {
                val tag = registry.getOrThrow(nsKey)
                if (tag !is AppendableTag<*>) {
                    throw IllegalArgumentException("Cannot append to a ${tag::class.qualifiedName} as it is not an AppendableTag")
                }
                tag
            } else {
                tagCons(nsKey, emptySet()).also { registry.register(it) }
            }

            val list = config.getOrThrow(key, ConfigAdapter.SET.from(ConfigAdapter.NAMESPACED_KEY))
            for (item in list) {
                tag.add(item)
            }
        }
    }

    private fun loadTags() {
        logger.info("Loading tags...")
        val start = System.currentTimeMillis()

        for (addon in RebarRegistry.ADDONS) {
            ConfigSection.fromResource(addon.javaPlugin, "tags/item.yml")?.let { loadTag(RebarRegistry.ITEM_TAGS, it, ::RebarItemTag) }
            ConfigSection.fromResource(addon.javaPlugin, "tags/block.yml")?.let { loadTag(RebarRegistry.BLOCK_TAGS, it, ::RebarBlockTag) }
            ConfigSection.fromResource(addon.javaPlugin, "tags/fluid.yml")?.let { loadTag(RebarRegistry.FLUID_TAGS, it, ::RebarFluidTag) }
        }

        val end = System.currentTimeMillis()
        logger.info("Loaded tags in ${(end - start) / 1000.0}s")
    }

    @JvmSynthetic
    internal fun preDisable() {
        // Anything that requires listeners to still be registered should be done here
        FluidPipePlacementService.cleanup()
        BlockStorage.cleanupEverything()
        EntityStorage.cleanupEverything()
        WorldStorage.saveAll()
    }

    override fun onDisable() {
        // Note: At this point all listeners have been unregistered
        RebarMetrics.save()
        scope.cancel()
    }

    override val javaPlugin = this

    override val material = Material.BEDROCK

    override val defaultLanguage: Locale = RebarConfig.DEFAULT_LANGUAGE
}

private fun addDefaultPermission(permission: String) {
    Bukkit.getPluginManager().addPermission(Permission(permission, PermissionDefault.TRUE))
}