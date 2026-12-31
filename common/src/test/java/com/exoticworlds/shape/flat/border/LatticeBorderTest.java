package com.exoticworlds.shape.flat.border;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.fold.WorldBorders;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

class LatticeBorderTest {
    private static final WorldLoopBounds BOUNDS = WorldLoopBounds.ofWidth(64);
    private static final int WIDTH_BLOCKS = 64 * 16;
    private static final int SKEW_BLOCKS = 5 * 16;
    private static final double HALF = 100.0;
    private static final int LONG_SKEW_CHUNKS = 300;
    private static final double LONG_CENTER = 1000.0;
    private static final long LONG_SEED = 20261009L;
    private static final int LONG_SAMPLES = 4000;

    private static final LatticeBorder TORUS = border(ShapeFixtures.torus(BOUNDS));
    private static final LatticeBorder SKEWED = border(FlatShape.latticeTorus(BOUNDS, 5));

    private static final LatticeBorder CYLINDER = border(ShapeFixtures.cylinder(
            new WorldLoopBounds(new AxisBounds.Looped(-32, 32), AxisBounds.Unbounded.INSTANCE)));
    private static final double PROBE = 0.01;

    private static LatticeBorder border(FlatShape shape) {
        return new LatticeBorder(PeriodicFolds.of(shape).getBlockLattice(), -HALF, HALF, -HALF, HALF);
    }

    @Test
    void onTheTorusTheBorderAcrossTheSeamIsTheNearestOne() {
        assertTrue(TORUS.isInside(WIDTH_BLOCKS - 74.0, 0.0, 0.0));
        assertEquals(26.0, TORUS.distanceToEdgeBlocks(WIDTH_BLOCKS - 74.0, 0.0));
        assertEquals(new Vec3(HALF - WorldBorders.CLAMP_INSET_BLOCKS, 64.0, 0.0), TORUS.clamped(300.0, 64.0, 0.0));
    }

    @Test
    void onASkewedWorldACopyAcrossTheZSeamIsInsideOnlyThroughItsXShift() {
        double x = 90.0 + SKEW_BLOCKS;
        double z = -4.0 + WIDTH_BLOCKS;

        assertTrue(SKEWED.isInside(x, z, 0.0));
        assertFalse(TORUS.isInside(x, z, 0.0));
        assertEquals(10.0, SKEWED.distanceToEdgeBlocks(x, z));
        assertEquals(new Vec3(x, 64.0, z), SKEWED.clamped(x, 64.0, z));
    }

    @Test
    void onASkewedWorldAPointOutsideClampsIntoTheBoxOfItsNearestCopy() {
        Vec3 clamped = SKEWED.clamped(300.0 + SKEW_BLOCKS, 64.0, WIDTH_BLOCKS);

        assertEquals(SKEW_BLOCKS + HALF - WorldBorders.CLAMP_INSET_BLOCKS, clamped.x);
        assertEquals(WIDTH_BLOCKS, clamped.z);
    }

    @Test
    void theTorusWallLeavesEveryCopyOfTheSquareOpen() {
        for (int xLaps = -1; xLaps <= 1; xLaps++) {
            for (int zLaps = -1; zLaps <= 1; zLaps++) {
                assertOpenSquareAt(TORUS, xLaps * WIDTH_BLOCKS, zLaps * WIDTH_BLOCKS);
            }
        }

        assertTrue(isWalled(TORUS, WIDTH_BLOCKS / 2.0, 0.0));
    }

    @Test
    void theSkewedWallStandsOnTheLatticeCopies() {
        for (int xLaps = -1; xLaps <= 1; xLaps++) {
            for (int zLaps = -1; zLaps <= 1; zLaps++) {
                assertOpenSquareAt(SKEWED, xLaps * WIDTH_BLOCKS + zLaps * SKEW_BLOCKS, zLaps * WIDTH_BLOCKS);
            }
        }
    }

    @Test
    void theCylinderWallRepeatsOnItsLoopedAxisAlone() {
        for (int xLaps = -1; xLaps <= 1; xLaps++) {
            assertOpenSquareAt(CYLINDER, xLaps * WIDTH_BLOCKS, 0.0);
        }

        assertTrue(isWalled(CYLINDER, 0.0, WIDTH_BLOCKS));
        assertTrue(isWalled(CYLINDER, 0.0, -WIDTH_BLOCKS));
    }

    @Test
    void theWallIsBuiltOnceAndIsTheSameFromEveryPoint() {
        VoxelShape wall = TORUS.getWall();

        assertSame(wall, TORUS.getWall());
        assertSame(wall, TORUS.orientWall(wall, WIDTH_BLOCKS - 74.0, 0.0));
    }

    private static void assertOpenSquareAt(LatticeBorder border, double centerX, double centerZ) {
        for (int side = -1; side <= 1; side += 2) {
            assertFalse(isWalled(border, centerX + side * (HALF - 0.5), centerZ), "inside X at " + centerX + ", " + centerZ);
            assertTrue(isWalled(border, centerX + side * (HALF + 0.5), centerZ), "outside X at " + centerX + ", " + centerZ);
            assertFalse(isWalled(border, centerX, centerZ + side * (HALF - 0.5)), "inside Z at " + centerX + ", " + centerZ);
            assertTrue(isWalled(border, centerX, centerZ + side * (HALF + 0.5)), "outside Z at " + centerX + ", " + centerZ);
        }
    }

    private static boolean isWalled(LatticeBorder border, double x, double z) {
        return Shapes.joinIsNotEmpty(border.getWall(),
                Shapes.box(x - PROBE, -PROBE, z - PROBE, x + PROBE, PROBE, z + PROBE), BooleanOp.AND);
    }

    @Test
    void onALongSkewedWorldTheEdgeIsMeasuredOnTheBestCopy() {
        TranslationLattice lattice = PeriodicFolds.of(
                FlatShape.latticeTorus(ShapeFixtures.loopedBounds(-512, 512, -8, 8), LONG_SKEW_CHUNKS)).getBlockLattice();
        LatticeBorder border = new LatticeBorder(lattice, LONG_CENTER - HALF, LONG_CENTER + HALF, -HALF, HALF);
        Random random = new Random(LONG_SEED);
        for (int sample = 0; sample < LONG_SAMPLES; sample++) {
            double x = random.nextInt(-lattice.getX().domainLength, lattice.getX().domainLength) + 0.5;
            double z = random.nextInt(-3 * lattice.getZ().domainLength, 3 * lattice.getZ().domainLength) + 0.5;
            assertEquals(deepestInside(lattice, x - LONG_CENTER, z), border.distanceToEdgeBlocks(x, z), "at " + x + ", " + z);
        }
    }

    private static double deepestInside(TranslationLattice lattice, double deltaX, double deltaZ) {
        int widthX = lattice.getX().domainLength;
        int widthZ = lattice.getZ().domainLength;
        long center = Math.round(deltaZ / widthZ);
        long reachLaps = widthX / widthZ + 2L;
        double deepest = Double.NEGATIVE_INFINITY;
        for (long laps = center - reachLaps; laps <= center + reachLaps; laps++) {
            double offsetZ = deltaZ - (double) laps * widthZ;
            double x = deltaX - (double) laps * lattice.getSkew();
            double lapped = x - Math.floor(x / widthX) * widthX;
            double offsetX = Math.min(lapped, widthX - lapped);
            deepest = Math.max(deepest, Math.min(HALF - offsetX, HALF - Math.abs(offsetZ)));
        }

        return deepest;
    }
}
