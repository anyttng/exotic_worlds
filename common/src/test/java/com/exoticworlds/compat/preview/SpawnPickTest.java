package com.exoticworlds.compat.preview;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.WorldLoopSizes;

import net.minecraft.core.BlockPos;

class SpawnPickTest {
    private static final WorldFold TORUS = MapFolds.torus(-16, 16);
    private static final WorldFold CYLINDER = MapFolds.cylinder(-16, 16);
    private static final WorldFold SKEWED = MapFolds.latticeTorus(-16, 16, 4);

    @Test
    void aPickOnACopyLandsInsideTheWorld() {
        assertEquals(new SpawnPoint(-14, 2), SpawnPick.at(TORUS, new BlockPos(300, 0, 40)),
                "300 is block -212 one 512-block lap on, inside chunk -14");
        assertEquals(new SpawnPoint(-4, -14), SpawnPick.at(SKEWED, new BlockPos(0, 0, 300)),
                "crossing the Z edge moves X back by the 64-block skew");
    }

    @Test
    void theEndlessAxisStaysInsideTheSpawnBounds() {
        int max = WorldLoopSizes.maxSpawnChunk(WorldLoopSizes.ENDLESS_AXIS_WIDTH);
        assertEquals(new SpawnPoint(2, max), SpawnPick.at(CYLINDER, new BlockPos(40, 0, 100_000_000)));
    }

    @Test
    void aPickOnACuboidsNetKeepsItsChunk() {
        assertEquals(new SpawnPoint(6, 2), SpawnPick.at(MapFolds.cuboid(2, 3, 2), new BlockPos(100, 0, 40)),
                "block 100, 40 stands on the net, inside chunk 6, 2");
    }

    @Test
    void thePinStandsOnThePickedChunksCenter() {
        assertEquals(new BlockPos(56, 0, -72), SpawnPick.pinOf(new SpawnPoint(3, -5)), "the center of chunk 3, -5");
    }
}
