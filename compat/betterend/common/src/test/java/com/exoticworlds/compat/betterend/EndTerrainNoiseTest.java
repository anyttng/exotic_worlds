package com.exoticworlds.compat.betterend;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

class EndTerrainNoiseTest {
    private static final long SEED = 0x1040L;

    private static final WorldLoopBounds BOUNDS = ShapeFixtures.loopedBounds(-40, 40, -24, 24);

    private static final int SKEW_CHUNKS = 13;

    private static final int STEP_CELLS = 9;

    private static final int[] UNITS_BLOCKS = {1, 4, 8};

    private static final double[] SCALES = {0.01, 0.05, 0.1};

    private static final double SURFACE_Y = 0.64;

    private static final double TOLERANCE = 1.0E-9;

    private static final OpenSimplexStandIn NOISE = new OpenSimplexStandIn(SEED);

    @Test
    void onASkewedEndThePlaneReadsTheSameAlongBothLatticeVectors() {
        EndTerrainLap lap = new EndTerrainLap(PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, SKEW_CHUNKS))));
        TranslationLattice lattice = PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, SKEW_CHUNKS)))
                .getBlockLattice();
        for (int unit : UNITS_BLOCKS) {
            for (double scale : SCALES) {
                for (int x = lattice.getX().lowerBound; x < lattice.getX().upperBound; x += STEP_CELLS * unit) {
                    for (int z = lattice.getZ().lowerBound; z < lattice.getZ().upperBound; z += STEP_CELLS * unit) {
                        String where = x + ", " + z + " in cells of " + unit + " at " + scale;
                        double here = plane(lap, x, z, unit, scale);
                        assertEquals(here, plane(lap, x + lattice.getX().domainLength, z, unit, scale), TOLERANCE,
                                where + " one X lap on");
                        assertEquals(here, plane(lap, x + lattice.getSkew(), z + lattice.getZ().domainLength, unit,
                                scale), TOLERANCE, where + " one Z lap on");
                    }
                }
            }
        }
    }

    @Test
    void onASkewedEndTheVolumeReadsTheSameAlongBothLatticeVectors() {
        EndTerrainLap lap = new EndTerrainLap(PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, SKEW_CHUNKS))));
        TranslationLattice lattice = PeriodicFold.require(WorldFolds.of(FlatShape.latticeTorus(BOUNDS, SKEW_CHUNKS)))
                .getBlockLattice();
        for (double scale : SCALES) {
            for (int x = lattice.getX().lowerBound; x < lattice.getX().upperBound; x += STEP_CELLS) {
                for (int z = lattice.getZ().lowerBound; z < lattice.getZ().upperBound; z += STEP_CELLS) {
                    String where = x + ", " + z + " at " + scale;
                    double here = volume(lap, x, z, scale);
                    assertEquals(here, volume(lap, x + lattice.getX().domainLength, z, scale), TOLERANCE,
                            where + " one X lap on");
                    assertEquals(here, volume(lap, x + lattice.getSkew(), z + lattice.getZ().domainLength, scale),
                            TOLERANCE, where + " one Z lap on");
                }
            }
        }
    }

    @Test
    void anUnskewedEndPassesTheArgumentAsGivenWithTheLapAsPeriod() {
        EndTerrainLap lap = new EndTerrainLap(PeriodicFold.require(WorldFolds.of(ShapeFixtures.torus(BOUNDS))));
        TranslationLattice lattice = PeriodicFold.require(WorldFolds.of(ShapeFixtures.torus(BOUNDS))).getBlockLattice();
        for (int unit : UNITS_BLOCKS) {
            for (double scale : SCALES) {
                double x = 3.0 * scale;
                double z = -7.0 * scale;
                assertEquals(NOISE.eval(x, z, (double) lattice.getX().domainLength / unit * scale,
                        (double) lattice.getZ().domainLength / unit * scale),
                        EndTerrainNoise.samplePlane(NOISE, lap, x, z, scale, scale, unit), "cells of " + unit);
            }
        }
    }

    private static double plane(EndTerrainLap lap, int blockX, int blockZ, int unit, double scale) {
        return EndTerrainNoise.samplePlane(NOISE, lap, Math.floorDiv(blockX, unit) * scale,
                Math.floorDiv(blockZ, unit) * scale, scale, scale, unit);
    }

    private static double volume(EndTerrainLap lap, int blockX, int blockZ, double scale) {
        return EndTerrainNoise.sampleVolume(NOISE, lap, blockX * scale, SURFACE_Y, blockZ * scale, scale, scale);
    }
}
