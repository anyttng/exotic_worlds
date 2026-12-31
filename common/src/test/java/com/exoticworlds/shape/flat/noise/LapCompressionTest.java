package com.exoticworlds.shape.flat.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

class LapCompressionTest {
    private static final int SHORTER_AXIS_BLOCKS = 384;

    private static final double HORIZONTAL_SHARE = 0.0;

    @Test
    void aSkewedLatticeLapsOnItsShorterAxisLikeItsTorus() {
        WorldFold skewed = WorldFolds.of(ShapeFixtures.latticeTorus(32, 24, 7));

        assertEquals(SHORTER_AXIS_BLOCKS, lapBlocks(skewed));
        assertEquals(SHORTER_AXIS_BLOCKS, lapBlocks(WorldFolds.of(ShapeFixtures.torus(32, 24))));
        assertTrue(LapCompression.isCompressible(skewed, HORIZONTAL_SHARE));
    }

    @Test
    void aShapeWithoutALapIsNotCompressed() {
        assertFalse(LapCompression.isCompressible(WorldFolds.NOOP, HORIZONTAL_SHARE));
        assertFalse(LapCompression.isCompressible(CuboidFixtures.cuboidFold(CuboidFixtures.atlases()[0]),
                HORIZONTAL_SHARE));
    }

    private static int lapBlocks(WorldFold fold) {
        return LapCompression.lapBlocks(PeriodicFold.require(fold));
    }
}
