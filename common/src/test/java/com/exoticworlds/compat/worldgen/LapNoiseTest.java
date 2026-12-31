package com.exoticworlds.compat.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;

class LapNoiseTest {
    private static final long SEED = 0x937L;

    private static final double[] CONDITION_SCALES = {0.03, 0.1, 0.2};

    private static final int BLOCK_STEP = 7;

    private static final int SURFACE_Y = 64;

    private static final double TOLERANCE = 1.0E-9;

    private static final int CYLINDER_WIDTH = 32;

    private static final int SKEW_CHUNKS = 13;

    private static final int SKEWED_STEP = 41;

    @Test
    void aConditionReadRepeatsOneLapOnOnATinyTorus() {
        assertRepeatsOnLoopingAxes(PeriodicFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-16, 16, -16, 16))));
    }

    @Test
    void aConditionReadRepeatsOneLapOnOnUnevenAxes() {
        assertRepeatsOnLoopingAxes(PeriodicFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-75, 75, -41, 41))));
    }

    @Test
    void aCylinderClosesTheLoopingAxisAndLeavesTheOtherOpen() {
        PeriodicFold cylinder = PeriodicFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X,
                CYLINDER_WIDTH)));
        assertRepeatsOnLoopingAxes(cylinder);
        for (double scale : CONDITION_SCALES) {
            assertEquals(OpenSimplexStandIn.UNBOUNDED, LapNoise.period(cylinder.getBlockLattice().getZ(), scale));
        }
    }

    @Test
    void onASkewedNetherAConditionReadRepeatsAlongBothLatticeVectors() {
        PeriodicFold fold = PeriodicFolds.of(
                FlatShape.latticeTorus(ShapeFixtures.loopedBounds(-40, 40, -24, 24), SKEW_CHUNKS));
        TranslationLattice lattice = fold.getBlockLattice();
        OpenSimplexStandIn noise = new OpenSimplexStandIn(SEED);
        int widthX = lattice.getX().domainLength;
        int widthZ = lattice.getZ().domainLength;
        for (double scale : CONDITION_SCALES) {
            for (int x = lattice.getX().lowerBound; x < lattice.getX().upperBound; x += SKEWED_STEP) {
                for (int z = lattice.getZ().lowerBound; z < lattice.getZ().upperBound; z += SKEWED_STEP) {
                    String where = x + ", " + z + " at scale " + scale;
                    double read = LapNoise.eval(noise, fold, x * scale, z * scale, scale, scale);
                    assertEquals(read, LapNoise.eval(noise, fold, (x + widthX) * scale, z * scale, scale, scale),
                            TOLERANCE, where + " one X lap on");
                    assertEquals(read, LapNoise.eval(noise, fold, (x + lattice.getSkew()) * scale, (z + widthZ) * scale,
                            scale, scale), TOLERANCE, where + " one Z lap on");
                    double volume = LapNoise.eval(noise, fold, x * scale, SURFACE_Y * scale, z * scale, scale, scale);
                    assertEquals(volume, LapNoise.eval(noise, fold, (x + lattice.getSkew()) * scale, SURFACE_Y * scale,
                            (z + widthZ) * scale, scale, scale), TOLERANCE, where + " one Z lap on in three dimensions");
                }
            }
        }
    }

    @Test
    void aCuboidReadsTheNoiseOfAWorldThatDoesNotLoop() {
        WorldFold cuboid = MapFolds.cuboid(2, 3, 2);
        OpenSimplexStandIn noise = new OpenSimplexStandIn(SEED);
        for (double scale : CONDITION_SCALES) {
            for (int block = -200; block < 200; block += BLOCK_STEP) {
                double x = block * scale;
                double z = -2 * block * scale;
                assertEquals(LapNoise.eval(noise, PeriodicFolds.NOOP, x, z, scale, scale),
                        LapNoise.eval(noise, cuboid, x, z, scale, scale));
                assertEquals(LapNoise.eval(noise, PeriodicFolds.NOOP, x, SURFACE_Y * scale, z, scale, scale),
                        LapNoise.eval(noise, cuboid, x, SURFACE_Y * scale, z, scale, scale));
            }
        }
    }

    private static void assertRepeatsOnLoopingAxes(PeriodicFold fold) {
        OpenSimplexStandIn noise = new OpenSimplexStandIn(SEED);
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            WrapDomain domain = fold.getBlockLattice().getAxis(axis);
            if (!domain.isLooped()) {
                continue;
            }

            for (double scale : CONDITION_SCALES) {
                for (int block = domain.lowerBound; block < domain.lowerBound + domain.domainLength;
                        block += BLOCK_STEP) {
                    int lapOn = block + domain.domainLength;
                    int other = block / 2;
                    int x = axis == Direction.Axis.X ? block : other;
                    int z = axis == Direction.Axis.X ? other : block;
                    int xLapOn = axis == Direction.Axis.X ? lapOn : other;
                    int zLapOn = axis == Direction.Axis.X ? other : lapOn;
                    String where = axis.getName() + " " + block + " at scale " + scale;
                    assertEquals(LapNoise.eval(noise, fold, x * scale, z * scale, scale, scale),
                            LapNoise.eval(noise, fold, xLapOn * scale, zLapOn * scale, scale, scale), TOLERANCE,
                            where);
                    assertEquals(LapNoise.eval(noise, fold, x * scale, SURFACE_Y * scale, z * scale, scale, scale),
                            LapNoise.eval(noise, fold, xLapOn * scale, SURFACE_Y * scale, zLapOn * scale, scale,
                                    scale),
                            TOLERANCE, where + " in three dimensions");
                }
            }
        }
    }
}
