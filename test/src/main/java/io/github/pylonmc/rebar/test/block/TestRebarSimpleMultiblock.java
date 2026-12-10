package io.github.pylonmc.rebar.test.block;

import io.github.pylonmc.rebar.block.MultiblockStructure;
import io.github.pylonmc.rebar.block.RebarBlock;
import io.github.pylonmc.rebar.block.interfaces.SimpleRebarMultiblock;
import io.github.pylonmc.rebar.block.context.BlockCreateContext;
import io.github.pylonmc.rebar.test.RebarTest;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.jetbrains.annotations.NotNull;


public class TestRebarSimpleMultiblock extends RebarBlock implements SimpleRebarMultiblock {

    public static final MultiblockStructure STRUCTURE = new MultiblockStructure()
            .add(1, 1, 4, TestBlocks.SIMPLE_BLOCK_KEY)
            .add(2, -1, 0, TestBlocks.SIMPLE_BLOCK_KEY);

    public static final NamespacedKey KEY = RebarTest.key("simple_multiblock");

    @SuppressWarnings("unused")
    public TestRebarSimpleMultiblock(Block block, BlockCreateContext context) {
        super(block, context);
    }

    @SuppressWarnings("unused")
    public TestRebarSimpleMultiblock(Block block, PersistentDataContainer pdc) {
        super(block, pdc);
    }

    @Override
    public @NotNull MultiblockStructure getStructure() {
        return STRUCTURE;
    }
}