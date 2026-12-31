package com.exoticworlds.shape.cuboid.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.engine.seam.SpreadArea;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.fold.CuboidFold;

class CuboidSpreadAreaTest {
    private static final CuboidFold CUBOID = CuboidFixtures.cuboidFold(CuboidAtlas.of(2, 3, 2, 0, 0));

    @Test
    void aCuboidAreaFitsInHalfItsSmallestEdge() {
        assertTrue(CuboidSpreadArea.of(CUBOID, area(16.0, 16.0)).isEmpty());
        assertTrue(CuboidSpreadArea.of(CUBOID, area(17.0, 0.0)).isPresent());
        assertTrue(CuboidSpreadArea.of(CUBOID, area(0.0, 17.0)).isPresent());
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

    private static SpreadArea spread(CuboidFold fold, SpreadArea.Bounds area) {
        return CuboidSpreadArea.of(fold, area).orElseThrow();
    }

    private static SpreadArea.Bounds area(double xSpanBlocks, double zSpanBlocks) {
        return new SpreadArea.Bounds(0.0, 0.0, xSpanBlocks, zSpanBlocks);
    }
}
