package com.exoticworlds.compat.worldgen.terraforged;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFold;

class RtfEntryTest {
    private static final int HALF_CHUNKS = 16;

    private static final int LAP_BLOCKS = 512;

    private static final int SKEW_CHUNKS = 3;

    private static final int SKEW_BLOCKS = 48;

    private static final int FAR_BLOCK = 100_000;

    @Test
    void aSkewedTorusFoldsBothCoordinatesOntoTheWorld() {
        WorldFold fold = MapFolds.latticeTorus(-HALF_CHUNKS, HALF_CHUNKS, SKEW_CHUNKS);
        int x = 100;
        int z = -40;
        int rawX = x + SKEW_BLOCKS + LAP_BLOCKS;
        int rawZ = z + LAP_BLOCKS;
        assertEquals(x, RtfEntry.foldX(fold, rawX, rawZ));
        assertEquals(z, RtfEntry.foldZ(fold, rawZ));
        assertEquals(x + 0.5F, RtfEntry.foldX(fold, rawX + 0.5F, rawZ + 0.5F));
        assertEquals(z + 0.5F, RtfEntry.foldZ(fold, rawZ + 0.5F));
    }

    @Test
    void aCuboidKeepsTheCoordinate() {
        WorldFold cuboid = MapFolds.cuboid(4, 6, 5);
        assertEquals(FAR_BLOCK, RtfEntry.foldX(cuboid, FAR_BLOCK, -FAR_BLOCK));
        assertEquals(-FAR_BLOCK, RtfEntry.foldZ(cuboid, -FAR_BLOCK));
        assertEquals(FAR_BLOCK + 0.5F, RtfEntry.foldX(cuboid, FAR_BLOCK + 0.5F, -FAR_BLOCK));
        assertEquals(-FAR_BLOCK + 0.5F, RtfEntry.foldZ(cuboid, -FAR_BLOCK + 0.5F));
    }
}
