package io.github.pylonmc.rebar.test.block;

import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.test.RebarTest;
import io.github.pylonmc.rebar.test.block.fluid.FluidConnector;
import io.github.pylonmc.rebar.test.block.fluid.FluidConsumer;
import io.github.pylonmc.rebar.test.block.fluid.FluidLimiter;
import io.github.pylonmc.rebar.test.block.fluid.FluidProducer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;


public final class TestBlocks {

    private TestBlocks() {}

    public static final NamespacedKey SIMPLE_BLOCK_KEY = RebarTest.key("simple_block");

    public static void register() {
        RebarBlock.register(RebarBlock.class, Material.AMETHYST_BLOCK, SIMPLE_BLOCK_KEY);
        RebarBlock.register(BlockWithField.class, Material.AMETHYST_BLOCK, BlockWithField.KEY);
        RebarBlock.register(TestRebarSimpleMultiblock.class, Material.AMETHYST_BLOCK, TestRebarSimpleMultiblock.KEY);
        RebarBlock.register(TickingErrorBlock.class, Material.AMETHYST_BLOCK, TickingErrorBlock.KEY);
        RebarBlock.register(TickingBlock.class, Material.AMETHYST_BLOCK, TickingBlock.KEY);
        RebarBlock.register(FluidConsumer.class, Material.AMETHYST_BLOCK, FluidConsumer.LAVA_CONSUMER_KEY);
        RebarBlock.register(FluidConsumer.class, Material.AMETHYST_BLOCK, FluidConsumer.WATER_CONSUMER_KEY);
        RebarBlock.register(FluidProducer.class, Material.AMETHYST_BLOCK, FluidProducer.LAVA_PRODUCER_KEY);
        RebarBlock.register(FluidProducer.class, Material.AMETHYST_BLOCK, FluidProducer.WATER_PRODUCER_KEY);
        RebarBlock.register(FluidLimiter.class, Material.AMETHYST_BLOCK, FluidLimiter.KEY);
        RebarBlock.register(FluidConnector.class, Material.AMETHYST_BLOCK, FluidConnector.KEY);
        RebarBlock.register(BlockEventError.class, Material.TARGET, BlockEventError.KEY);
    }
}
