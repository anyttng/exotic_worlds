package com.exoticworlds.shape.flat.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.seam.SpreadArea;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

class LatticeSpreadAreaTest {
    private static final WorldLoopBounds BOUNDS = WorldLoopBounds.ofWidth(64);
    private static final int WIDTH_BLOCKS = 64 * 16;
    private static final int HALF = WIDTH_BLOCKS / 2;
    private static final int SKEW_BLOCKS = 5 * 16;

    private static final PeriodicFold TORUS = PeriodicFold.require(WorldFolds.of(ShapeFixtures.torus(BOUNDS)));
    private static final PeriodicFold SKEWED =
            PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, 5)));
    private static final PeriodicFold X_ONLY = PeriodicFold.require(WorldFolds.of(ShapeFixtures.cylinder(
            new WorldLoopBounds(new AxisBounds.Looped(-32, 32), AxisBounds.Unbounded.INSTANCE))));

    private static final SpreadArea.Bounds WHOLE_WORLD =
            new SpreadArea.Bounds(-WIDTH_BLOCKS, -WIDTH_BLOCKS, WIDTH_BLOCKS, WIDTH_BLOCKS);

    @Test
    void anAreaCoveringTheWorldWrapsBothAxesWithoutClamping() {
        SpreadArea.Confined confined = spread(TORUS, WHOLE_WORLD).confine(HALF + 88.0, -HALF - 188.0);

        assertEquals(-HALF + 88.0, confined.x());
        assertEquals(HALF - 188.0, confined.z());
        assertFalse(confined.isClamped());
    }

    @Test
    void anAreaNarrowerThanTheWorldClampsItsClosedAxis() {
        SpreadArea.Confined confined = spread(TORUS, new SpreadArea.Bounds(-100.0, -WIDTH_BLOCKS, 100.0, WIDTH_BLOCKS))
                .confine(300.0, -300.0);

        assertEquals(100.0, confined.x());
        assertEquals(-300.0, confined.z());
        assertTrue(confined.isClamped());
    }

    @Test
    void aZLapOnTheSkewedLatticeShiftsXByTheSkew() {
        SpreadArea.Confined confined = spread(SKEWED, WHOLE_WORLD).confine(0.0, HALF + 88.0);

        assertEquals(-SKEW_BLOCKS, confined.x());
        assertEquals(-HALF + 88.0, confined.z());
        assertFalse(confined.isClamped());
    }

    @Test
    void anAreaFitsInHalfTheWorldOnlyWhileNeitherDiagonalFolds() {
        assertTrue(LatticeSpreadArea.of(TORUS, area(HALF - 12.0, HALF - 12.0)).isEmpty());
        assertTrue(LatticeSpreadArea.of(TORUS, area(HALF + 88.0, 0.0)).isPresent());
        assertTrue(LatticeSpreadArea.of(TORUS, area(0.0, HALF + 88.0)).isPresent());
    }

    @Test
    void aRandomRangeOpensToTheLapOnlyWhereTheAreaCoversALoopedAxis() {
        assertEquals(new SpreadArea.Bounds(-HALF, -HALF, HALF, HALF), spread(TORUS, WHOLE_WORLD).getRandomBounds());

        SpreadArea.Bounds narrow = new SpreadArea.Bounds(-100.0, -WIDTH_BLOCKS, 100.0, WIDTH_BLOCKS);
        assertEquals(new SpreadArea.Bounds(-100.0, -HALF, 100.0, HALF), spread(TORUS, narrow).getRandomBounds());

        int cylinderHalf = 32 * 16;
        assertEquals(new SpreadArea.Bounds(-cylinderHalf, -WIDTH_BLOCKS, cylinderHalf, WIDTH_BLOCKS),
                spread(X_ONLY, WHOLE_WORLD).getRandomBounds());
    }

    private static SpreadArea spread(PeriodicFold fold, SpreadArea.Bounds area) {
        return LatticeSpreadArea.of(fold, area).orElseThrow();
    }

    private static SpreadArea.Bounds area(double xSpanBlocks, double zSpanBlocks) {
        return new SpreadArea.Bounds(0.0, 0.0, xSpanBlocks, zSpanBlocks);
    }
}
