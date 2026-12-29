package io.github.pylonmc.rebar.test.test.block;

import io.github.pylonmc.rebar.block.BlockStorage;
import io.github.pylonmc.rebar.test.base.SyncTest;
import io.github.pylonmc.rebar.test.block.TestBlocks;
import io.github.pylonmc.rebar.test.block.TestRebarSimpleMultiblock;
import io.github.pylonmc.rebar.test.util.TestUtil;
import org.bukkit.Chunk;
import org.bukkit.Location;

import static org.assertj.core.api.Assertions.assertThat;


public class SimpleMultiblockTest extends SyncTest {

    public static void assertMultiblockFormed(Location multiblockLocation, boolean formed) {
        assertThat(BlockStorage.get(multiblockLocation))
                .isInstanceOfSatisfying(TestRebarSimpleMultiblock.class, block ->
                        assertThat(block.isFormedAndFullyLoaded()).isEqualTo(formed)
                );
    }

    @Override
    protected void test() {
        Chunk chunk = TestUtil.getRandomChunkSync(false);

        Location multiblockLocation = chunk.getBlock(5, 100, 5).getLocation();
        Location component1Location = multiblockLocation.clone().add(1, 1, 4);
        Location component2Location = multiblockLocation.clone().add(2, -1, 0);

        BlockStorage.placeBlock(multiblockLocation, TestRebarSimpleMultiblock.KEY);
        assertMultiblockFormed(multiblockLocation, false);

        BlockStorage.placeBlock(component1Location, TestBlocks.SIMPLE_BLOCK_KEY);
        
        assertMultiblockFormed(multiblockLocation, false);

        BlockStorage.placeBlock(component2Location, TestBlocks.SIMPLE_BLOCK_KEY);
        
        assertMultiblockFormed(multiblockLocation, true);

        BlockStorage.breakBlock(component2Location);
        
        assertMultiblockFormed(multiblockLocation, false);

        chunk.setForceLoaded(false);
        chunk.unload();
        chunk.load();
        chunk.setForceLoaded(true);

        BlockStorage.placeBlock(component2Location, TestBlocks.SIMPLE_BLOCK_KEY);
        
        assertMultiblockFormed(multiblockLocation, true);

        BlockStorage.breakBlock(multiblockLocation);
        BlockStorage.placeBlock(multiblockLocation, TestRebarSimpleMultiblock.KEY);

        
        assertMultiblockFormed(multiblockLocation, true);

        chunk.setForceLoaded(false);
        chunk.unload();
    }
}
