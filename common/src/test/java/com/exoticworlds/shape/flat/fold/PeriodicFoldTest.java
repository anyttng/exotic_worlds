package com.exoticworlds.shape.flat.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.core.Direction;

class PeriodicFoldTest {
    private static final WorldLoopBounds BOUNDS = ShapeFixtures.loopedBounds(-48, 16, 0, 20);
    private static final int SKEW_CHUNKS = 5;

    private static PeriodicFold periodOf(WorldFold fold) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        assertSame(fold, periodic);
        return periodic;
    }

    private static void assertSpans(PeriodicFold fold) {
        assertEquals(BOUNDS, fold.getBounds());
        assertTrue(fold.isLooped(Direction.Axis.X));
        assertTrue(fold.isLooped(Direction.Axis.Z));
        assertFalse(fold.isLooped(Direction.Axis.Y));
        assertEquals(-48, fold.getMinChunk(Direction.Axis.X));
        assertEquals(64, fold.getWidthChunks(Direction.Axis.X));
        assertEquals(-768, fold.getMinBlock(Direction.Axis.X));
        assertEquals(256, fold.getMaxBlock(Direction.Axis.X));
        assertEquals(1024, fold.getWidthBlocks(Direction.Axis.X));
        assertEquals(0, fold.getMinChunk(Direction.Axis.Z));
        assertEquals(20, fold.getWidthChunks(Direction.Axis.Z));
        assertEquals(0, fold.getMinBlock(Direction.Axis.Z));
        assertEquals(320, fold.getMaxBlock(Direction.Axis.Z));
        assertEquals(320, fold.getWidthBlocks(Direction.Axis.Z));
        assertTrue(fold.getChunkLattice().areBothLooped());
        assertTrue(fold.getBlockLattice().areBothLooped());
    }

    @Test
    void aTorusHasAPeriodOnBothAxes() {
        PeriodicFold fold = periodOf(WorldFolds.of(ShapeFixtures.torus(BOUNDS)));

        assertSpans(fold);
        assertTrue(fold.isDecomposedPerAxis());
        assertFalse(fold.getChunkLattice().isSkewed());
    }

    @Test
    void aSkewedTorusCarriesItsSkew() {
        PeriodicFold fold = periodOf(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, SKEW_CHUNKS)));

        assertSpans(fold);
        assertFalse(fold.isDecomposedPerAxis());
        assertEquals(5, fold.getChunkLattice().getSkew());
        assertEquals(80, fold.getBlockLattice().getSkew());
    }

    @Test
    void aCylinderHasNoPeriodOnItsOpenAxis() {
        PeriodicFold fold = periodOf(
                WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, 64))));

        assertTrue(fold.isLooped(Direction.Axis.X));
        assertEquals(64, fold.getWidthChunks(Direction.Axis.X));
        assertFalse(fold.isLooped(Direction.Axis.Z));
        assertFalse(fold.getChunkLattice().getZ().isLooped());
        assertThrows(IllegalArgumentException.class, () -> fold.getWidthChunks(Direction.Axis.Z));
    }

    @Test
    void aCuboidHasNoPeriod() {
        WorldFold fold = WorldFolds.of(new CuboidShape(16, 16, 16));

        assertNull(PeriodicFold.of(fold));
        assertThrows(IllegalStateException.class, () -> PeriodicFold.require(fold));
    }

    @Test
    void aRequiredPeriodIsTheFoldItself() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(BOUNDS));

        assertSame(fold, PeriodicFold.require(fold));
    }

    @Test
    void noFoldHasNoPeriod() {
        assertNull(PeriodicFold.of(null));
    }
}
