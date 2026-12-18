package com.exoticworlds.core.fold.cuboid;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.AxisExtent;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

class CuboidEmptyCornerTest {
    private static final int Y = 64;
    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(CuboidAtlas.of(2, 3, 2, 0, 0));

    @Test
    void theExtentOfEachAxisIsTheNetsProjection() {
        assertEquals(new AxisExtent(0, 127), CUBOID.getExtentBlocks(Direction.Axis.X));
        assertEquals(new AxisExtent(0, 111), CUBOID.getExtentBlocks(Direction.Axis.Z));
    }

    @Test
    void aRegionWhereTwoEdgesReachAlikeInAnyOfTheFourCornersCoversOne() {
        assertTrue(CUBOID.isCoveringEmptyCorner(region(10, 10, 20, 20)));
        assertTrue(CUBOID.isCoveringEmptyCorner(region(70, 10, 80, 20)));
        assertTrue(CUBOID.isCoveringEmptyCorner(region(10, 90, 20, 100)));
        assertTrue(CUBOID.isCoveringEmptyCorner(region(70, 90, 80, 100)));
    }

    @Test
    void aRegionWithBothCornersOnFacesAcrossAnEmptyCornerCoversIt() {
        assertTrue(CUBOID.isCoveringEmptyCorner(region(30, 30, 33, 33)));
    }

    @Test
    void aRegionInACornerThatOneEdgeReachesFirstCoversNone() {
        assertFalse(CUBOID.isCoveringEmptyCorner(region(110, 10, 120, 20)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(100, 28, 110, 35)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(30, 10, 31, 20)));
    }

    @Test
    void aRegionPastNoFaceEdgeCoversAnEmptyCorner() {
        assertTrue(CUBOID.isCoveringEmptyCorner(region(-10, -10, -5, -5)));
    }

    @Test
    void aRegionOnAFaceOrAcrossOneEdgeCoversNone() {
        assertFalse(CUBOID.isCoveringEmptyCorner(region(40, 40, 50, 50)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(60, 40, 70, 50)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(36, -4, 43, 3)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(36, 108, 43, 115)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(-4, 40, 3, 50)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(124, 40, 131, 50)));
        assertFalse(CUBOID.isCoveringEmptyCorner(region(28, 40, 36, 50)));
    }

    private static BoundingBox region(int minX, int minZ, int maxX, int maxZ) {
        return new BoundingBox(minX, Y, minZ, maxX, Y, maxZ);
    }
}
