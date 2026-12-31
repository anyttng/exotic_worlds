package com.exoticworlds.compat.freeterraforged.banding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.worldgen.terraforged.RtfLap;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.noise.ClimateScaleCompression;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;

import net.minecraft.core.Direction;

class BandingLatticeTest {
    private static final int NARROW_CHUNKS = 256;

    private static final int SKEW_CHUNKS = 37;

    private static final int REGION_BLOCKS = 300;

    private static final double COMPACT_FACTOR = 4.0;

    private static final int[] BLOCKS = {-4096, -2501, -17, 0, 913, 3333, 4095};

    private static final double CLOSE = 1.0E-3;

    @Test
    void aBlockAndItsCopyOneLapOnReadOneRegion() {
        PeriodicFold fold = torus();
        int lap = fold.getBlockLattice().getX().domainLength;
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame frame = RtfLap.getFrame();
            for (double compression : new double[] {ClimateScaleCompression.NO_COMPRESSION, COMPACT_FACTOR}) {
                for (int x : BLOCKS) {
                    for (int z : BLOCKS) {
                        assertEquals(BandingLattice.x(frame, compression, x, z, REGION_BLOCKS),
                                BandingLattice.x(frame, compression, x + lap, z, REGION_BLOCKS), CLOSE);
                        assertEquals(BandingLattice.z(frame, compression, z, REGION_BLOCKS),
                                BandingLattice.z(frame, compression, z + lap, REGION_BLOCKS), CLOSE);
                    }
                }
            }
        }
    }

    @Test
    void aBlockAndItsCopyOneSkewedLapOnReadOneRegion() {
        PeriodicFold fold = PeriodicFolds.of(new FlatShape(
                ShapeFixtures.loopedBounds(-NARROW_CHUNKS, NARROW_CHUNKS, -NARROW_CHUNKS, NARROW_CHUNKS), SKEW_CHUNKS, null));
        int lap = fold.getBlockLattice().getZ().domainLength;
        int skew = fold.getBlockLattice().getSkew();
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame frame = RtfLap.getFrame();
            for (int x : BLOCKS) {
                for (int z : BLOCKS) {
                    double here = BandingLattice.x(frame, ClimateScaleCompression.NO_COMPRESSION, x, z, REGION_BLOCKS);
                    double copy = BandingLattice.x(frame, ClimateScaleCompression.NO_COMPRESSION, x + skew, z + lap,
                            REGION_BLOCKS);
                    int cellZ = (int) Math.floor(BandingLattice.z(frame, ClimateScaleCompression.NO_COMPRESSION, z,
                            REGION_BLOCKS));
                    int copyCellZ = (int) Math.floor(BandingLattice.z(frame, ClimateScaleCompression.NO_COMPRESSION,
                            z + lap, REGION_BLOCKS));
                    assertEquals(
                            BandingLattice.foldX(frame, ClimateScaleCompression.NO_COMPRESSION,
                                    (int) Math.floor(here), cellZ, REGION_BLOCKS),
                            BandingLattice.foldX(frame, ClimateScaleCompression.NO_COMPRESSION,
                                    (int) Math.floor(copy), copyCellZ, REGION_BLOCKS),
                            "the copy of " + x + " " + z + " one Z lap on lands in another region");
                }
            }
        }
    }

    @Test
    void aRegionIsNeverLargerThanFreeTerraForgedsAndShrinksWithCompactBiomes() {
        PeriodicFold fold = torus();
        int lap = fold.getBlockLattice().getX().domainLength;
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame frame = RtfLap.getFrame();
            double plain = lap / BandingLattice.x(frame, ClimateScaleCompression.NO_COMPRESSION, lap - 1, 0,
                    REGION_BLOCKS);
            double compact = lap / BandingLattice.x(frame, COMPACT_FACTOR, lap - 1, 0, REGION_BLOCKS);
            assertTrue(plain <= REGION_BLOCKS + CLOSE * lap, "a region grew to " + plain + " blocks");
            assertTrue(compact <= REGION_BLOCKS / COMPACT_FACTOR + CLOSE * lap,
                    "a region under Compact biomes stayed at " + compact + " blocks");
        }
    }

    @Test
    void aCellAndItsCopyOnePeriodOnHashAlike() {
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(torus())) {
            RtfLap.Frame frame = RtfLap.getFrame();
            int period = frame.cells(Direction.Axis.X, 1.0 / REGION_BLOCKS);
            for (int cell = -period; cell <= period; cell++) {
                assertEquals(BandingLattice.foldX(frame, ClimateScaleCompression.NO_COMPRESSION, cell, 0, REGION_BLOCKS),
                        BandingLattice.foldX(frame, ClimateScaleCompression.NO_COMPRESSION, cell + period, 0,
                                REGION_BLOCKS));
                assertEquals(BandingLattice.foldZ(frame, ClimateScaleCompression.NO_COMPRESSION, cell, REGION_BLOCKS),
                        BandingLattice.foldZ(frame, ClimateScaleCompression.NO_COMPRESSION, cell + period,
                                REGION_BLOCKS));
            }
        }
    }

    @Test
    void anOpenAxisShrinksByTheLoopingAxisFactorOnACylinder() {
        for (Direction.Axis loop : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            PeriodicFold fold = cylinder(loop);
            int lap = fold.getBlockLattice().getAxis(loop).domainLength;
            try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
                RtfLap.Frame frame = RtfLap.getFrame();
                double regionsPerBlock = (double) frame.cells(loop, 1.0 / REGION_BLOCKS) / lap;
                for (int open : BLOCKS) {
                    double region = loop == Direction.Axis.X
                            ? BandingLattice.z(frame, ClimateScaleCompression.NO_COMPRESSION, open, REGION_BLOCKS)
                            : BandingLattice.x(frame, ClimateScaleCompression.NO_COMPRESSION, open, 0, REGION_BLOCKS);
                    assertEquals(open * regionsPerBlock, region, CLOSE, "looping on " + loop + " at " + open);
                }
            }
        }
    }

    @Test
    void anUnshapedWorldKeepsFreeTerraForgedsRegion() {
        RtfLap.Frame frame = RtfLap.getFrame();
        for (int block : BLOCKS) {
            assertEquals((double) block / REGION_BLOCKS,
                    BandingLattice.x(frame, ClimateScaleCompression.NO_COMPRESSION, block, 0, REGION_BLOCKS), CLOSE);
            assertEquals((double) block / REGION_BLOCKS,
                    BandingLattice.z(frame, ClimateScaleCompression.NO_COMPRESSION, block, REGION_BLOCKS), CLOSE);
        }
    }

    private static PeriodicFold cylinder(Direction.Axis loop) {
        AxisBounds looped = new AxisBounds.Looped(-NARROW_CHUNKS, NARROW_CHUNKS);
        return PeriodicFolds.of(ShapeFixtures.cylinder(loop == Direction.Axis.X
                ? new WorldLoopBounds(looped, AxisBounds.Unbounded.INSTANCE)
                : new WorldLoopBounds(AxisBounds.Unbounded.INSTANCE, looped)));
    }

    private static PeriodicFold torus() {
        return PeriodicFolds.of(ShapeFixtures.torus(
                ShapeFixtures.loopedBounds(-NARROW_CHUNKS, NARROW_CHUNKS, -NARROW_CHUNKS, NARROW_CHUNKS)));
    }
}
