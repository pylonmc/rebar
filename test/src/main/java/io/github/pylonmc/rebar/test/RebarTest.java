package io.github.pylonmc.rebar.test;

import io.github.pylonmc.rebar.addon.RebarAddon;
import io.github.pylonmc.rebar.block.interfaces.CargoRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidBufferRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.FluidTankRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.ProcessorRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.RecipeProcessorRebarBlock;
import io.github.pylonmc.rebar.block.interfaces.TickingRebarBlock;
import io.github.pylonmc.rebar.config.RebarConfig;
import io.github.pylonmc.rebar.datatypes.RebarSerializers;
import io.github.pylonmc.rebar.electricity.ElectricityManager;
import io.github.pylonmc.rebar.entity.interfaces.TickingRebarEntity;
import io.github.pylonmc.rebar.fluid.FluidPointType;
import io.github.pylonmc.rebar.fluid.VirtualFluidPoint;
import io.github.pylonmc.rebar.logistics.LogisticGroupType;
import io.github.pylonmc.rebar.processor.RebarProcessor;
import io.github.pylonmc.rebar.recipe.RecipeType;
import io.github.pylonmc.rebar.test.base.Test;
import io.github.pylonmc.rebar.test.base.TestResult;
import io.github.pylonmc.rebar.test.block.TestBlocks;
import io.github.pylonmc.rebar.test.entity.TestEntities;
import io.github.pylonmc.rebar.test.fluid.TestFluids;
import io.github.pylonmc.rebar.test.item.TestItems;
import io.github.pylonmc.rebar.test.recipe.TestRecipes;
import io.github.pylonmc.rebar.test.test.block.*;
import io.github.pylonmc.rebar.test.test.electricity.*;
import io.github.pylonmc.rebar.test.test.entity.*;
import io.github.pylonmc.rebar.test.test.fluid.*;
import io.github.pylonmc.rebar.test.test.i18n.TranslationFallbackTest;
import io.github.pylonmc.rebar.test.test.item.RebarItemStackInterfaceTest;
import io.github.pylonmc.rebar.test.test.item.BrewingStandFuelTest;
import io.github.pylonmc.rebar.test.test.misc.GametestTest;
import io.github.pylonmc.rebar.test.test.recipe.CraftingTest;
import io.github.pylonmc.rebar.test.test.recipe.FurnaceTest;
import io.github.pylonmc.rebar.test.test.serializer.*;
import io.github.pylonmc.rebar.test.util.BedrockWorldGenerator;
import io.github.pylonmc.rebar.test.util.TestUtil;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import io.github.pylonmc.rebar.util.gui.ProgressItem;
import io.github.pylonmc.rebar.util.position.BlockPosition;
import io.github.pylonmc.rebar.util.position.ChunkPosition;
import io.github.pylonmc.rebar.waila.PlayerWailaConfig;
import io.github.pylonmc.rebar.waila.Waila;
import kotlin.Pair;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldLoadEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.apache.commons.lang3.StringUtils;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.joml.Vector3i;
import xyz.xenondevs.invui.inventory.VirtualInventory;

@Slf4j
public class RebarTest extends JavaPlugin implements RebarAddon, Listener {
    @Accessors(fluent = true)
    @Getter
    private static RebarTest instance;
    public static World testWorld;
    private static final boolean MANUAL_SHUTDOWN = Boolean.parseBoolean(System.getenv("MANUAL_SHUTDOWN"));

    private static @NotNull List<Test> initTests() {
        List<Test> tests = new ArrayList<>();

        tests.add(new BlockStorageAddTest());
        tests.add(new BlockStorageChunkReloadTest());
        tests.add(new BlockStorageFilledChunkTest());
        tests.add(new BlockStorageMissingSchemaTest());
        tests.add(new BlockStorageRemoveTest());
        tests.add(new SimpleMultiblockTest());
        tests.add(new TickingBlockTest());
        tests.add(new TickingBlockErrorTest());
        tests.add(new BlockEventErrorTest());

        tests.add(new RebarItemStackInterfaceTest());
        tests.add(new BrewingStandFuelTest());

        tests.add(new GametestTest());
        tests.add(new TranslationFallbackTest());

        PersistentDataContainer pdc1 = ItemStack.of(Material.DIAMOND).getPersistentDataContainer().getAdapterContext().newPersistentDataContainer();
        pdc1.set(NamespacedKey.minecraft("test_data_1"), PersistentDataType.LONG, 42L);
        pdc1.set(NamespacedKey.minecraft("test_data_2"), PersistentDataType.STRING, "Hello, world!");
        pdc1.set(NamespacedKey.minecraft("test_data_3"), PersistentDataType.BOOLEAN, true);
        PersistentDataContainer pdc2 = ItemStack.of(Material.DIAMOND).getPersistentDataContainer().getAdapterContext().newPersistentDataContainer();
        pdc2.set(NamespacedKey.minecraft("test_data_4"), PersistentDataType.LONG, 24L);
        pdc2.set(NamespacedKey.minecraft("test_data_5"), PersistentDataType.STRING, "!dlrow ,olleH");
        pdc2.set(NamespacedKey.minecraft("test_data_6"), PersistentDataType.BOOLEAN, false);
        Inventory inventory = Bukkit.createInventory(null, 27);
        inventory.addItem(ItemStack.empty(), ItemStack.of(Material.DIAMOND), ItemStack.of(Material.CLAY_BALL), ItemStack.empty(), TestItems.STICKY_STICK_STACK);
        ProgressItem progressItem = new ProgressItem(Material.IRON_AXE, true);
        progressItem.setProgress(0.42);
        progressItem.setTotalTimeSeconds(42);

        tests.add(DualSerializerTest.of("byte", (byte) 42, RebarSerializers.BYTE, RebarSerializers.B_BYTE));
        tests.add(DualSerializerTest.of("short", (short) 42, RebarSerializers.SHORT, RebarSerializers.B_SHORT));
        tests.add(DualSerializerTest.of("int", 42, RebarSerializers.INTEGER, RebarSerializers.B_INTEGER));
        tests.add(DualSerializerTest.of("long", 42L, RebarSerializers.LONG, RebarSerializers.B_LONG));
        tests.add(DualSerializerTest.of("float", 42.0f, RebarSerializers.FLOAT, RebarSerializers.B_FLOAT));
        tests.add(DualSerializerTest.of("double", 42.0, RebarSerializers.DOUBLE, RebarSerializers.B_DOUBLE));
        tests.add(DualSerializerTest.of("boolean", true, RebarSerializers.BOOLEAN, RebarSerializers.B_BOOLEAN));
        tests.add(DualSerializerTest.of("string", "Hello, world!", RebarSerializers.STRING, RebarSerializers.B_STRING));
        tests.add(DualSerializerTest.of("char", 'A', RebarSerializers.CHAR, RebarSerializers.B_CHAR));
        tests.add(DualSerializerTest.of("byte-array", new byte[] { 41, 42, 43 }, RebarSerializers.BYTE_ARRAY, RebarSerializers.B_BYTE_ARRAY, Arrays::equals, Arrays::toString));
        tests.add(DualSerializerTest.of("int-array", new int[] { 41, 42, 43 }, RebarSerializers.INTEGER_ARRAY, RebarSerializers.B_INTEGER_ARRAY, Arrays::equals, Arrays::toString));
        tests.add(DualSerializerTest.of("long-array", new long[] { 41L, 42L, 43L }, RebarSerializers.LONG_ARRAY, RebarSerializers.B_LONG_ARRAY, Arrays::equals, Arrays::toString));
        tests.add(DualSerializerTest.of("pdc", pdc1, RebarSerializers.TAG_CONTAINER, RebarSerializers.B_TAG_CONTAINER));
        tests.add(SerializerTest.of("list-string", List.of("Hello", "world"), RebarSerializers.LIST.listTypeFrom(RebarSerializers.STRING), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("b-list-string", List.of("Hello", "world"), RebarSerializers.B_LIST.listTypeFrom(RebarSerializers.B_STRING), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("list-int", List.of(41, 42, 43), RebarSerializers.LIST.listTypeFrom(RebarSerializers.INTEGER), list -> StringUtils.join(",", list)));
        tests.add(SerializerTest.of("b-list-int", List.of(41, 42, 43), RebarSerializers.B_LIST.listTypeFrom(RebarSerializers.B_INTEGER), list -> StringUtils.join(",", list)));
        tests.add(SerializerTest.of("list-pdc", List.of(pdc1, pdc2), RebarSerializers.LIST.listTypeFrom(RebarSerializers.TAG_CONTAINER), list -> StringUtils.join(",", list)));
        tests.add(SerializerTest.of("b-list-pdc", List.of(pdc1, pdc2), RebarSerializers.B_LIST.listTypeFrom(RebarSerializers.B_TAG_CONTAINER), list -> StringUtils.join(",", list)));
        tests.add(SerializerTest.of("set-string", Set.of("Hello", "world"), RebarSerializers.SET.setTypeFrom(RebarSerializers.STRING), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("b-set-string", Set.of("Hello", "world"), RebarSerializers.B_SET.setTypeFrom(RebarSerializers.B_STRING), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("set-int", Set.of(41, 42, 43), RebarSerializers.SET.setTypeFrom(RebarSerializers.INTEGER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("b-set-int", Set.of(41, 42, 43), RebarSerializers.B_SET.setTypeFrom(RebarSerializers.B_INTEGER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("set-pdc", Set.of(pdc1, pdc2), RebarSerializers.SET.setTypeFrom(RebarSerializers.TAG_CONTAINER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("b-set-pdc", Set.of(pdc1, pdc2), RebarSerializers.B_SET.setTypeFrom(RebarSerializers.B_TAG_CONTAINER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("map-string-to-int", Map.of("one", 41, "two", 42), RebarSerializers.MAP.mapTypeFrom(RebarSerializers.STRING, RebarSerializers.INTEGER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("b-map-string-to-int", Map.of("one", 41, "two", 42), RebarSerializers.B_MAP.mapTypeFrom(RebarSerializers.B_STRING, RebarSerializers.B_INTEGER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("map-string-to-pdc", Map.of("first", pdc1, "second", pdc2), RebarSerializers.MAP.mapTypeFrom(RebarSerializers.STRING, RebarSerializers.TAG_CONTAINER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("b-map-string-to-pdc", Map.of("first", pdc1, "second", pdc2), RebarSerializers.B_MAP.mapTypeFrom(RebarSerializers.B_STRING, RebarSerializers.B_TAG_CONTAINER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("map-pdc-to-int", Map.of(pdc1, 41, pdc2, 42), RebarSerializers.MAP.mapTypeFrom(RebarSerializers.TAG_CONTAINER, RebarSerializers.INTEGER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("b-map-pdc-to-int", Map.of(pdc1, 41, pdc2, 42), RebarSerializers.B_MAP.mapTypeFrom(RebarSerializers.B_TAG_CONTAINER, RebarSerializers.B_INTEGER), c -> StringUtils.join(",", c)));
        tests.add(SerializerTest.of("pair-string-to-int", new Pair<>("Hello", 42), RebarSerializers.PAIR.pairTypeFrom(RebarSerializers.STRING, RebarSerializers.INTEGER)));
        tests.add(SerializerTest.of("b-pair-string-to-int", new Pair<>("Hello", 42), RebarSerializers.B_PAIR.pairTypeFrom(RebarSerializers.B_STRING, RebarSerializers.B_INTEGER)));
        tests.add(SerializerTest.of("pair-pdc-to-string", new Pair<>(pdc1, "Hello"), RebarSerializers.PAIR.pairTypeFrom(RebarSerializers.TAG_CONTAINER, RebarSerializers.STRING)));
        tests.add(SerializerTest.of("b-pair-pdc-to-string", new Pair<>(pdc1, "Hello"), RebarSerializers.B_PAIR.pairTypeFrom(RebarSerializers.B_TAG_CONTAINER, RebarSerializers.B_STRING)));
        tests.add(SerializerTest.of("pair-int-to-pdc", new Pair<>(42, pdc1), RebarSerializers.PAIR.pairTypeFrom(RebarSerializers.INTEGER, RebarSerializers.TAG_CONTAINER)));
        tests.add(SerializerTest.of("b-pair-int-to-pdc", new Pair<>(42, pdc1), RebarSerializers.B_PAIR.pairTypeFrom(RebarSerializers.B_INTEGER, RebarSerializers.B_TAG_CONTAINER)));

        tests.add(DualSerializerTest.of("key", new NamespacedKey("namespace", "key"), RebarSerializers.NAMESPACED_KEY, RebarSerializers.B_NAMESPACED_KEY));
        tests.add(DualSerializerTest.of("uuid", UUID.randomUUID(), RebarSerializers.UUID, RebarSerializers.B_UUID));
        tests.add(DualSerializerTest.of("vector", new Vector(41, 42, 43), RebarSerializers.VECTOR, RebarSerializers.B_VECTOR));
        tests.add(DualSerializerTest.of("vector3i", new Vector3i(41, 42, 43), RebarSerializers.VECTOR3I, RebarSerializers.B_VECTOR3I));
        tests.add(DualSerializerTest.of("vector3f", new Vector3f(41, 42, 43), RebarSerializers.VECTOR3F, RebarSerializers.B_VECTOR3F));
        tests.add(DualSerializerTest.of("vector3d", new Vector3d(41, 42, 43), RebarSerializers.VECTOR3D, RebarSerializers.B_VECTOR3D));
        tests.add(DualSerializerTest.of("world", testWorld, RebarSerializers.WORLD, RebarSerializers.B_WORLD));
        tests.add(DualSerializerTest.of("blockposition-without-world", new BlockPosition(41, 42, 43), RebarSerializers.BLOCK_POSITION, RebarSerializers.B_BLOCK_POSITION));
        tests.add(DualSerializerTest.of("blockposition-with-world", new BlockPosition(testWorld, 41, 42, 43), RebarSerializers.BLOCK_POSITION, RebarSerializers.B_BLOCK_POSITION));
        tests.add(DualSerializerTest.of("blockface", BlockFace.NORTH, RebarSerializers.BLOCK_FACE, RebarSerializers.B_BLOCK_FACE));
        tests.add(DualSerializerTest.of("chunkposition-without-world", new ChunkPosition(41, 42), RebarSerializers.CHUNK_POSITION, RebarSerializers.B_CHUNK_POSITION));
        tests.add(DualSerializerTest.of("chunkposition-with-world", new ChunkPosition(testWorld, 41, 42), RebarSerializers.CHUNK_POSITION, RebarSerializers.B_CHUNK_POSITION));
        tests.add(DualSerializerTest.of("location-without-world", new Location(null, 41, 42, 43), RebarSerializers.LOCATION, RebarSerializers.B_LOCATION));
        tests.add(DualSerializerTest.of("location-with-world", new Location(testWorld, 41, 42, 43), RebarSerializers.LOCATION, RebarSerializers.B_LOCATION));
        tests.add(DualSerializerTest.of("itemstack-default", ItemStack.of(Material.DIAMOND), RebarSerializers.ITEM_STACK, RebarSerializers.B_ITEM_STACK));
        tests.add(DualSerializerTest.of("itemstack-custom", TestItems.STICKY_STICK_STACK, RebarSerializers.ITEM_STACK, RebarSerializers.B_ITEM_STACK));
        tests.add(SerializerTest.of("readable-itemstack-default", ItemStack.of(Material.DIAMOND), RebarSerializers.ITEM_STACK_READABLE));
        tests.add(SerializerTest.of("readable-itemstack-custom", TestItems.STICKY_STICK_STACK, RebarSerializers.ITEM_STACK_READABLE));
        tests.add(DualSerializerTest.of("inventory", inventory, RebarSerializers.INVENTORY, RebarSerializers.B_INVENTORY, (i1, i2) -> Arrays.deepEquals(i1.getContents(), i2.getContents())));
        tests.add(DualSerializerTest.of("virtualinventory", new VirtualInventory(new ItemStack[] { null, ItemStack.of(Material.DIAMOND), ItemStack.of(Material.CLAY_BALL), null, TestItems.STICKY_STICK_STACK }), RebarSerializers.VIRTUAL_INVENTORY, RebarSerializers.B_VIRTUAL_INVENTORY, (i1, i2) -> i1.getUuid().equals(i2.getUuid()) && Arrays.deepEquals(i1.getUnsafeItems(), i2.getUnsafeItems())));
        tests.add(DualSerializerTest.of("material", Material.DIAMOND, RebarSerializers.MATERIAL, RebarSerializers.B_MATERIAL));
        tests.add(DualSerializerTest.of("blockdata", Material.DIAMOND_BLOCK.createBlockData(), RebarSerializers.BLOCK_DATA, RebarSerializers.B_BLOCK_DATA));
        tests.add(DualSerializerTest.of("rebarfluid", TestFluids.WATER, RebarSerializers.REBAR_FLUID, RebarSerializers.B_REBAR_FLUID));
        tests.add(DualSerializerTest.of("fluidwithamount", TestFluids.WATER.withAmount(1000), RebarSerializers.FLUID_WITH_AMOUNT, RebarSerializers.B_FLUID_WITH_AMOUNT));
        tests.add(DualSerializerTest.of("fluidconnectionpoint", new VirtualFluidPoint(UUID.randomUUID(), new BlockPosition(41, 42, 43), FluidPointType.INTERSECTION, Set.of(UUID.randomUUID(), UUID.randomUUID())), RebarSerializers.FLUID_CONNECTION_POINT, RebarSerializers.B_FLUID_CONNECTION_POINT));
        tests.add(DualSerializerTest.of("logisticpointtype", LogisticGroupType.BOTH, RebarSerializers.LOGISTIC_POINT_TYPE, RebarSerializers.B_LOGISTIC_POINT_TYPE));
        tests.add(DualSerializerTest.of("duration", Duration.ofSeconds(42, 42), RebarSerializers.DURATION, RebarSerializers.B_DURATION));
        tests.add(DualSerializerTest.of("progressitem", progressItem, RebarSerializers.PROGRESS_ITEM, RebarSerializers.B_PROGRESS_ITEM));
        tests.add(DualSerializerTest.of("component", Component.text("Hello, world!"), RebarSerializers.COMPONENT, RebarSerializers.B_COMPONENT));
        tests.add(DualSerializerTest.of("component-styled", Component.text("Hello, world!").color(NamedTextColor.AQUA).decorate(TextDecoration.BOLD), RebarSerializers.COMPONENT, RebarSerializers.B_COMPONENT));
        tests.add(DualSerializerTest.of("processor", new RebarProcessor(42, 42), RebarSerializers.PROCESSOR, RebarSerializers.B_PROCESSOR));
        tests.add(DualSerializerTest.of("cargoblockdata", new CargoRebarBlock.Companion.CargoBlockData(Map.of(BlockFace.UP, "test41", BlockFace.WEST, "test42"), 42), RebarSerializers.CARGO_BLOCK_DATA, RebarSerializers.B_CARGO_BLOCK_DATA));
        tests.add(DualSerializerTest.of("wailatype", Waila.Type.ACTIONBAR, RebarSerializers.WAILA_TYPE, RebarSerializers.B_WAILA_TYPE));
        tests.add(DualSerializerTest.of("playerwailaconfig", new PlayerWailaConfig(true, false, Waila.Type.BOSSBAR), RebarSerializers.PLAYER_WAILA_CONFIG, RebarSerializers.B_PLAYER_WAILA_CONFIG));
        tests.add(DualSerializerTest.of("playercullingconfig", RebarConfig.CullingEngineConfig.DEFAULT_CULLING_PRESET.toPlayerConfig(), RebarSerializers.PLAYER_CULLING_CONFIG, RebarSerializers.B_PLAYER_CULLING_CONFIG));
        tests.add(DualSerializerTest.of("fluidbufferdata", new FluidBufferRebarBlock.Companion.FluidBufferData(41, 42, true, false), RebarSerializers.FLUID_BUFFER_DATA, RebarSerializers.B_FLUID_BUFFER_DATA));
        tests.add(DualSerializerTest.of("fluidtankdata-without-fluid", new FluidTankRebarBlock.Companion.FluidTankData(null, 41, 42, true, false), RebarSerializers.FLUID_TANK_DATA, RebarSerializers.B_FLUID_TANK_DATA));
        tests.add(DualSerializerTest.of("fluidtankdata-with-fluid", new FluidTankRebarBlock.Companion.FluidTankData(TestFluids.LAVA, 41, 42, true, false), RebarSerializers.FLUID_TANK_DATA, RebarSerializers.B_FLUID_TANK_DATA));
        tests.add(DualSerializerTest.of("processordata", new ProcessorRebarBlock.ProcessorData(41, null, progressItem), RebarSerializers.PROCESSOR_DATA, RebarSerializers.B_PROCESSOR_DATA));
        tests.add(DualSerializerTest.of("recipeprocessordata-without-recipes", new RecipeProcessorRebarBlock.RecipeProcessorData<>(RecipeType.VANILLA_SHAPED, null, 42, 41, progressItem, null), RebarSerializers.RECIPE_PROCESSOR_DATA, RebarSerializers.B_RECIPE_PROCESSOR_DATA));
        tests.add(DualSerializerTest.of("recipeprocessordata-with-recipes", new RecipeProcessorRebarBlock.RecipeProcessorData<>(RecipeType.VANILLA_SHAPED, TestRecipes.STICKY_STICK_RECIPE, 42, 41, progressItem, TestRecipes.STICKY_STICK_RECIPE), RebarSerializers.RECIPE_PROCESSOR_DATA, RebarSerializers.B_RECIPE_PROCESSOR_DATA));
        tests.add(DualSerializerTest.of("tickingblockdata", new TickingRebarBlock.Companion.TickingBlockData(42, true, null), RebarSerializers.TICKING_BLOCK_DATA, RebarSerializers.B_TICKING_BLOCK_DATA));
        tests.add(DualSerializerTest.of("tickingentitydata", new TickingRebarEntity.Companion.TickingEntityData(42, true, null), RebarSerializers.TICKING_ENTITY_DATA, RebarSerializers.B_TICKING_ENTITY_DATA));

        tests.add(new CraftingTest());
        tests.add(new FurnaceTest());

        tests.add(new EntityStorageSimpleTest());
        tests.add(new EntityStorageUnregisteredEntityTest());
        tests.add(new EntityStorageChunkReloadTest());
        tests.add(new EntityEventErrorTest());

        tests.add(new FluidConnectionTest());
        tests.add(new FluidCyclicConnectionsTest());
        tests.add(new FluidTickerTest());
        tests.add(new FluidTickerTestWithMixedFluids());
        tests.add(new FluidPartialReloadTest());
        tests.add(new FluidFlowRateTest());
        tests.add(new FluidPredicateTest());

        tests.add(new SimpleElectricNetworkTest());
        tests.add(new SinglyConnectedElectricNetworkTest());
        tests.add(new MultipleProducerElectricNetworkTest());
        tests.add(new LimitedElectricNetworkTest());
        tests.add(new UnidirectionalElectricNetworkTest());
        tests.add(new MergeElectricNetworkTest());
        tests.add(new SeriesConsumerElectricNetworkTest());
        tests.add(new AcceptorElectricNetworkTest());

        tests.add(new BinaryBvhTreeTest());

        return tests;
    }

    private static void run() {
        Logger logger = instance.getLogger();

        // Create world - can't do this on enable due to plugin loading on STARTUP rather than POSTWORLD
        TestUtil.runSync(() -> {
            World world = new WorldCreator("gametests")
                    .generator(new BedrockWorldGenerator())
                    .environment(World.Environment.NORMAL)
                    .createWorld();
            assert world != null; // shut up intellij // you can't make me, you fool. I will destroy you silly mortals.
            testWorld = world;

            testWorld.setGameRule(GameRules.SPAWN_MOBS, false);
            testWorld.setGameRule(GameRules.SPAWN_PATROLS, false);
            testWorld.setGameRule(GameRules.SPAWN_WANDERING_TRADERS, false);

            try {
                // TODO get rid of these and convert registration to static blocks
                TestBlocks.register();
                TestItems.register();
                TestEntities.register();
                TestFluids.register();
                TestRecipes.register();
            } catch (Exception e) {
                instance().getLogger().severe("Failed to set up tests");
                e.printStackTrace();
                communicateFailure();
                if (!MANUAL_SHUTDOWN) {
                    Bukkit.shutdown();
                }
            }
        }).join();

        // Tests must be initialised on main thread
        List<Test> tests = TestUtil.runSync(RebarTest::initTests).join();
        int totalTests = tests.size();

        String testMask = System.getenv("TEST_MASK");
        if (testMask != null) {
            Pattern mask = Pattern.compile(testMask);

            tests.removeIf(test -> !mask.matcher(test.getKey().toString()).matches());
        }

        logger.info("[ ===== STARTING TESTS ===== ]");
        logger.info("%s/%s TESTS TO RUN".formatted(tests.size(), totalTests));

        Instant start = Instant.now();
        List<TestResult> results = tests.stream()
                .map(Test::start)
                .toList();

        List<NamespacedKey> succeeded = results.stream()
                .filter(TestResult::success)
                .map(TestResult::key)
                .toList();
        List<NamespacedKey> failed = results.stream()
                .filter(r -> !r.success())
                .map(TestResult::key)
                .toList();
        Instant end = Instant.now();


        logger.info("[ ===== TEST SUMMARY ===== ]");
        logger.info("%s/%s TESTS PASSED"
                .formatted(succeeded.size(), succeeded.size() + failed.size()));

        if (!failed.isEmpty()) {
            String failedString = failed.stream()
                    .map(NamespacedKey::toString)
                    .collect(Collectors.joining(", "));
            logger.info("FAILED: %s".formatted(failedString));

            communicateFailure();
        }

        logger.info("TOTAL TIME TAKEN: %dms".formatted(Duration.between(start, end).toMillis()));

        if (!MANUAL_SHUTDOWN) {
            logger.info("Testing complete; shutting down server...");
            Bukkit.shutdown();
        }
    }

    private static void communicateFailure() {
        // Communicate back to the runServer task that the tests failed
        try {
            new File("tests-failed").createNewFile();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void onEnable() {
        registerWithRebar();
        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("Test addon enabled!");

        instance = this;

        if (Boolean.parseBoolean(System.getenv("NO_TEST"))) {
            return;
        }

        ElectricityManager.dontAutoTickNetworks(true);

        TestUtil.runAsync(RebarTest::run, 1);
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent event) {
        event.getWorld().setGameRule(GameRules.SPAWN_MOBS, false);
        event.getWorld().setGameRule(GameRules.SPAWN_PATROLS, false);
        event.getWorld().setGameRule(GameRules.SPAWN_MONSTERS, false);
        event.getWorld().setGameRule(GameRules.SPAWN_WANDERING_TRADERS, false);
        event.getWorld().setGameRule(GameRules.SPAWN_PHANTOMS, false);
        event.getWorld().setGameRule(GameRules.SPAWN_WARDENS, false);
    }

    @Override
    public @NotNull JavaPlugin getJavaPlugin() {
        return this;
    }

    public static @NotNull NamespacedKey key(String key) {
        return new NamespacedKey(instance, key);
    }

    @Override
    public @NotNull Material getMaterial() {
        return Material.WAXED_WEATHERED_CUT_COPPER_STAIRS;
    }

    @Override
    public @NotNull Locale getDefaultLanguage() {
        return Locale.ENGLISH;
    }
}
