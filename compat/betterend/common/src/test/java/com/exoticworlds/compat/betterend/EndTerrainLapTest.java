package com.exoticworlds.compat.betterend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.core.Direction;

class EndTerrainLapTest {
    private static final WorldLoopBounds BOUNDS = ShapeFixtures.loopedBounds(-40, 40, -24, 24);

    private static final int SKEW_CHUNKS = 13;

    private static final int CYLINDER_CHUNKS = 80;

    private static final int STEP = 37;

    private static final double TOLERANCE = 1.0E-9;

    @Test
    void onASkewedEndTheFoldReadsTheSameAlongBothLatticeVectors() {
        EndTerrainLap lap = skewed();
        TranslationLattice lattice = lattice();
        int widthX = lattice.getX().domainLength;
        int widthZ = lattice.getZ().domainLength;
        for (int x = 3 * lattice.getX().lowerBound; x < 3 * lattice.getX().upperBound; x += STEP) {
            for (int z = 3 * lattice.getZ().lowerBound; z < 3 * lattice.getZ().upperBound; z += STEP) {
                String where = x + ", " + z;
                assertEquals(lap.foldX(x, z), lap.foldX(x + widthX, z), where + " one X lap on");
                assertEquals(lap.foldX(x, z), lap.foldX(x + lattice.getSkew(), z + widthZ), where + " one Z lap on");
                assertEquals(lap.foldZ(z), lap.foldZ(z + widthZ), where + " one Z lap on");
            }
        }
    }

    @Test
    void onASkewedEndTheFrameTakesAZLapAsNoShiftAlongX() {
        EndTerrainLap lap = skewed();
        TranslationLattice lattice = lattice();
        for (int x = lattice.getX().lowerBound; x < lattice.getX().upperBound; x += STEP) {
            for (int z = lattice.getZ().lowerBound; z < lattice.getZ().upperBound; z += STEP) {
                String where = x + ", " + z;
                assertEquals(lap.frameX(x, z) + lattice.getX().domainLength,
                        lap.frameX(x + lattice.getX().domainLength, z), TOLERANCE, where + " one X lap on");
                assertEquals(lap.frameX(x, z), lap.frameX(x + lattice.getSkew(), z + lattice.getZ().domainLength),
                        TOLERANCE, where + " one Z lap on");
            }
        }
    }

    @Test
    void anUnskewedEndKeepsTheFrameAndTheFoldPerAxis() {
        EndTerrainLap lap = new EndTerrainLap(PeriodicFold.require(WorldFolds.of(ShapeFixtures.torus(BOUNDS))));
        TranslationLattice lattice = PeriodicFold.require(WorldFolds.of(ShapeFixtures.torus(BOUNDS))).getBlockLattice();
        for (int x = 3 * lattice.getX().lowerBound; x < 3 * lattice.getX().upperBound; x += STEP) {
            for (int z = 3 * lattice.getZ().lowerBound; z < 3 * lattice.getZ().upperBound; z += STEP) {
                assertEquals(x, lap.frameX(x, z), x + ", " + z);
                assertEquals(lattice.getX().fold(x), lap.foldX(x, z), x + ", " + z);
                assertEquals(lattice.getZ().fold(z), lap.foldZ(z), x + ", " + z);
            }
        }
    }

    @Test
    void aCylinderEndLeavesTheOpenAxisUnbounded() {
        EndTerrainLap lap = new EndTerrainLap(PeriodicFold.require(
                WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, CYLINDER_CHUNKS)))));
        assertEquals(OpenSimplexStandIn.UNBOUNDED, lap.period(Direction.Axis.Z, 1.0));
    }

    @Test
    void aCuboidEndHasNoLap() {
        assertNull(EndTerrainLap.of(MapFolds.cuboid(2, 3, 2)));
    }

    private static EndTerrainLap skewed() {
        return new EndTerrainLap(PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, SKEW_CHUNKS))));
    }

    private static TranslationLattice lattice() {
        return PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, SKEW_CHUNKS))).getBlockLattice();
    }
}
