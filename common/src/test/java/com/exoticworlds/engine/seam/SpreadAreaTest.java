package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidFixtures;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.world.ShapeFixtures;
import com.exoticworlds.core.world.WorldLoopBounds;
import com.exoticworlds.core.world.WorldLoopBounds.AxisBounds;

class SpreadAreaTest {
    private static final WorldLoopBounds BOUNDS = WorldLoopBounds.ofWidth(64);
    private static final int WIDTH_BLOCKS = 64 * 16;
    private static final int HALF = WIDTH_BLOCKS / 2;
    private static final int SKEW_BLOCKS = 5 * 16;

    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(BOUNDS));
    private static final WorldFold SKEWED = WorldFolds.of(FlatShape.latticeTorus(BOUNDS, 5));
    private static final WorldFold X_ONLY = WorldFolds.of(ShapeFixtures.cylinder(
            new WorldLoopBounds(new AxisBounds.Looped(-32, 32), AxisBounds.Unbounded.INSTANCE)));
    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(CuboidAtlas.of(2, 3, 2, 0, 0));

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
        assertNull(SpreadArea.of(TORUS, area(HALF - 12.0, HALF - 12.0)));
        assertNotNull(SpreadArea.of(TORUS, area(HALF + 88.0, 0.0)));
        assertNotNull(SpreadArea.of(TORUS, area(0.0, HALF + 88.0)));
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

    @Test
    void aCuboidAreaFitsInHalfItsSmallestEdge() {
        assertNull(SpreadArea.of(CUBOID, area(16.0, 16.0)));
        assertNotNull(SpreadArea.of(CUBOID, area(17.0, 0.0)));
        assertNotNull(SpreadArea.of(CUBOID, area(0.0, 17.0)));
    }

    @Test
    void aWideCuboidAreaDrawsAndClampsInItsOwnSquare() {
        SpreadArea.Bounds square = new SpreadArea.Bounds(-200.0, -150.0, 300.0, 250.0);
        SpreadArea spread = spread(CUBOID, square);

        assertEquals(square, spread.getRandomBounds());

        SpreadArea.Confined outside = spread.confine(400.0, -300.0);
        assertEquals(300.0, outside.x());
        assertEquals(-150.0, outside.z());
        assertTrue(outside.isClamped());

        SpreadArea.Confined inside = spread.confine(10.0, 20.0);
        assertEquals(10.0, inside.x());
        assertEquals(20.0, inside.z());
        assertFalse(inside.isClamped());
    }

    private static SpreadArea spread(WorldFold fold, SpreadArea.Bounds area) {
        SpreadArea spread = SpreadArea.of(fold, area);
        assertNotNull(spread);
        return spread;
    }

    private static SpreadArea.Bounds area(double xSpanBlocks, double zSpanBlocks) {
        return new SpreadArea.Bounds(0.0, 0.0, xSpanBlocks, zSpanBlocks);
    }
}
