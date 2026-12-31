package com.exoticworlds.compat.worldgen.terraforged;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;

import net.minecraft.core.Direction;

class RtfLapTest {
    private static final int NARROW_CHUNKS = 256;

    private static final int WIDE_CHUNKS = 5000;

    private static final int CONTINENT_SCALE = 3000;

    private static final double CONTINENT_FREQUENCY = 1.0 / (CONTINENT_SCALE * 4.0);

    private static final double[] FREQUENCIES = {1.0 / 3.0, 1.0 / 97.0, 1.0 / 1500.0, CONTINENT_FREQUENCY, 1.0 / 90000.0};

    private static final double SIZE_EPSILON = 1.0E-9;

    private static final int SKEW_CHUNKS = 37;

    private static final float SEAM_STEP = 0.01F;

    private static final double CLOSE = 1.0E-3;

    private static final float[] ALONG_FRACTIONS = {0.0F, 0.3F, 0.71F};

    private static final int CELL_REACH = 2;

    @Test
    void aFeatureOnTheLapIsNeverLargerThanTheModsOwn() {
        for (PeriodicFold fold : new PeriodicFold[] {torus(NARROW_CHUNKS), torus(WIDE_CHUNKS),
                cylinder(Direction.Axis.X, NARROW_CHUNKS), cylinder(Direction.Axis.Z, NARROW_CHUNKS)}) {
            try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
                RtfLap.Frame getFrame = RtfLap.getFrame();
                for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                    for (double frequency : FREQUENCIES) {
                        float snapped = getFrame.snappedFrequency(axis, (float) frequency);
                        assertTrue(snapped >= (float) frequency * (1.0 - SIZE_EPSILON),
                                "a feature of frequency " + frequency + " grew to " + snapped + " on " + axis);
                    }
                }
            }
        }
    }

    @Test
    void aLatticeClosesOnWholeCellsPerLap() {
        PeriodicFold fold = torus(NARROW_CHUNKS);
        int lapBlocks = fold.getBlockLattice().getX().domainLength;
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            int cells = getFrame.cells(Direction.Axis.X, CONTINENT_FREQUENCY);
            assertEquals(cells, lapBlocks * getFrame.snappedFrequency(Direction.Axis.X, (float) CONTINENT_FREQUENCY), 1.0E-4);
            assertTrue(cells >= 2, "a torus keeps at least two cells per lap");
        }
    }

    @Test
    void anOpenAxisShrinksByTheLoopingAxisFactorOnACylinder() {
        for (Direction.Axis loop : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            Direction.Axis open = loop == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(cylinder(loop, NARROW_CHUNKS))) {
                RtfLap.Frame getFrame = RtfLap.getFrame();
                for (double frequency : FREQUENCIES) {
                    assertEquals(RtfLap.NO_PERIOD, getFrame.cells(open, frequency));
                    double factor = getFrame.snappedFrequency(loop, (float) frequency) / frequency;
                    assertEquals(frequency * factor, getFrame.snappedFrequency(open, (float) frequency),
                            frequency * factor * SIZE_EPSILON, "looping on " + loop + " at frequency " + frequency);
                    assertEquals(getFrame.cellRatio(loop, frequency), getFrame.cellRatio(open, frequency),
                            "looping on " + loop + " at frequency " + frequency);
                    assertEquals(getFrame.snappedAngular(loop, (float) frequency),
                            getFrame.snappedAngular(open, (float) frequency),
                            "looping on " + loop + " at frequency " + frequency);
                    try (RtfLap.Frame.Scope lattice = getFrame.octave(frequency)) {
                        float loopScale = loop == Direction.Axis.X ? getFrame.getXScale() : getFrame.getZScale();
                        float openScale = loop == Direction.Axis.X ? getFrame.getZScale() : getFrame.getXScale();
                        assertEquals(loopScale, openScale, "looping on " + loop + " at frequency " + frequency);
                    }
                }
            }
        }
    }

    @Test
    void aTorusSnapsEachAxisOnItsOwnLap() {
        PeriodicFold fold = skewed(NARROW_CHUNKS);
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                double lap = getFrame.lap(axis);
                for (double frequency : FREQUENCIES) {
                    int cells = getFrame.cells(axis, frequency);
                    assertEquals((float) (cells / lap), getFrame.snappedFrequency(axis, (float) frequency),
                            axis + " at frequency " + frequency);
                    assertEquals(lap * frequency / cells, getFrame.cellRatio(axis, frequency),
                            axis + " at frequency " + frequency);
                }
            }
        }
    }

    @Test
    void anUnshapedWorldKeepsTheModsOwnFrequency() {
        RtfLap.Frame frame = RtfLap.getFrame();
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            for (double frequency : FREQUENCIES) {
                assertEquals((float) frequency, frame.snappedFrequency(axis, (float) frequency));
                assertEquals(1.0, frame.cellRatio(axis, frequency));
                assertEquals((float) frequency, frame.snappedAngular(axis, (float) frequency));
            }
        }
    }

    @Test
    void aCuboidBindsNoLapAndKeepsTheModsOwnFrequency() {
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(MapFolds.cuboid(4, 6, 5))) {
            RtfLap.Frame frame = RtfLap.getFrame();
            assertFalse(frame.isBound());
            assertEquals(RtfLap.NO_SKEW, frame.getSkew());
            for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                for (double frequency : FREQUENCIES) {
                    assertEquals(RtfLap.NO_PERIOD, frame.cells(axis, frequency));
                    assertEquals((float) frequency, frame.snappedFrequency(axis, (float) frequency));
                }
            }
        }
    }

    @Test
    void aScaleCarriesTheLapIntoTheScaledUnits() {
        PeriodicFold fold = torus(NARROW_CHUNKS);
        int lapBlocks = fold.getBlockLattice().getX().domainLength;
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold);
                RtfLap.Frame.Scope scaled = RtfLap.getFrame().scale(0.5, 0.25)) {
            assertEquals(lapBlocks * 0.5, RtfLap.getFrame().lap(Direction.Axis.X));
            assertEquals(lapBlocks * 0.25, RtfLap.getFrame().lap(Direction.Axis.Z));
        }

        assertFalse(RtfLap.getFrame().isBound());
    }

    @Test
    void aPointIsSeatedOnTheCopyNearestItsAnchor() {
        PeriodicFold fold = torus(NARROW_CHUNKS);
        int lapBlocks = fold.getBlockLattice().getX().domainLength;
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            assertEquals(100.0 + lapBlocks, getFrame.seatX(100.0, 0.0, lapBlocks - 50.0, 0.0));
            assertEquals(-100.0, getFrame.seatX(-100.0 + lapBlocks, 0.0, 0.0, 0.0));
        }
    }

    @Test
    void aSkewedLatticeBindsTheFrameWithItsSkew() {
        PeriodicFold fold = skewed(NARROW_CHUNKS);
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            assertEquals(fold.getBlockLattice().getX().domainLength, getFrame.lap(Direction.Axis.X));
            assertEquals(fold.getBlockLattice().getZ().domainLength, getFrame.lap(Direction.Axis.Z));
            assertEquals(fold.getBlockLattice().getSkew(), getFrame.getSkew());
        }

        assertEquals(RtfLap.NO_SKEW, RtfLap.getFrame().getSkew());
    }

    @Test
    void aCellOneZLapOnFoldsAsTheCellItCopies() {
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(skewed(NARROW_CHUNKS))) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            for (double frequency : FREQUENCIES) {
                try (RtfLap.Frame.Scope lattice = getFrame.octave(frequency)) {
                    int xPeriod = getFrame.cells(Direction.Axis.X, frequency);
                    int zPeriod = getFrame.cells(Direction.Axis.Z, frequency);
                    int skewCells = (int) Math.round(getFrame.getSkew() * getFrame.getXScale());
                    for (int cellZ = -CELL_REACH; cellZ <= CELL_REACH; cellZ++) {
                        for (int cellX = -CELL_REACH; cellX <= CELL_REACH; cellX++) {
                            int folded = getFrame.foldX(cellX, cellZ);
                            assertEquals(folded, getFrame.foldX(cellX + skewCells, cellZ + zPeriod));
                            assertEquals(folded, getFrame.foldX(cellX + xPeriod, cellZ));
                            assertEquals(getFrame.foldZ(cellZ), getFrame.foldZ(cellZ + zPeriod));
                        }
                    }
                }
            }
        }
    }

    @Test
    void theSkewedSeamStepsByAWholeCellLatticeVector() {
        PeriodicFold fold = skewed(NARROW_CHUNKS);
        int xLapBlocks = fold.getBlockLattice().getX().domainLength;
        float seam = fold.getBlockLattice().getZ().domainLength;
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            for (double frequency : FREQUENCIES) {
                try (RtfLap.Frame.Scope lattice = getFrame.octave(frequency)) {
                    int xPeriod = getFrame.cells(Direction.Axis.X, frequency);
                    int zPeriod = getFrame.cells(Direction.Axis.Z, frequency);
                    int skewCells = (int) Math.round(getFrame.getSkew() * getFrame.getXScale());
                    for (float fraction : ALONG_FRACTIONS) {
                        float x = fraction * xLapBlocks;
                        double uStep = (getFrame.latticeX(x, seam - SEAM_STEP) - getFrame.latticeX(x, seam + SEAM_STEP))
                                * (double) getFrame.getXScale() - skewCells;
                        double vStep = (getFrame.shiftZ(seam - SEAM_STEP) - getFrame.shiftZ(seam + SEAM_STEP))
                                * (double) getFrame.getZScale() - zPeriod;
                        double uResidual = uStep - xPeriod * Math.rint(uStep / xPeriod);
                        assertEquals(0.0, uResidual, CLOSE + 2.0 * SEAM_STEP * getFrame.getXScale(),
                                "x " + x + " at frequency " + frequency);
                        assertEquals(0.0, vStep, CLOSE + 2.0 * SEAM_STEP * getFrame.getZScale(),
                                "x " + x + " at frequency " + frequency);
                    }
                }
            }
        }
    }

    @Test
    void aLatticePositionReadsBackAsTheBlockItCameFrom() {
        PeriodicFold fold = skewed(NARROW_CHUNKS);
        int xLapBlocks = fold.getBlockLattice().getX().domainLength;
        int zLapBlocks = fold.getBlockLattice().getZ().domainLength;
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            for (double frequency : FREQUENCIES) {
                try (RtfLap.Frame.Scope lattice = getFrame.octave(frequency)) {
                    float x = ALONG_FRACTIONS[1] * xLapBlocks;
                    float z = ALONG_FRACTIONS[2] * zLapBlocks;
                    assertEquals(x, getFrame.outerX(getFrame.latticeX(x, z), getFrame.shiftZ(z)), CLOSE,
                            "at frequency " + frequency);
                }
            }
        }
    }

    @Test
    void aPointOneZLapFromItsAnchorIsSeatedOnTheAnchorsCopy() {
        PeriodicFold fold = skewed(NARROW_CHUNKS);
        int zLapBlocks = fold.getBlockLattice().getZ().domainLength;
        int skew = fold.getBlockLattice().getSkew();
        try (RtfLap.Frame.Scope bound = RtfLap.getFrame().bind(fold)) {
            RtfLap.Frame getFrame = RtfLap.getFrame();
            assertEquals(200.0, getFrame.seatZ(200.0 + zLapBlocks, 200.0));
            assertEquals(100.0, getFrame.seatX(100.0 + skew, 200.0 + zLapBlocks, 100.0, 200.0));
            assertEquals(100.0, getFrame.seatX(100.0 - skew, 200.0 - zLapBlocks, 100.0, 200.0));
        }
    }

    @Test
    void theLapFlagFollowsTheServerHoldingALoopedWorld() {
        Object loopedServer = new Object();
        Object plainServer = new Object();
        RtfLap.follow(loopedServer, true);
        assertTrue(RtfLap.isActive());
        RtfLap.follow(loopedServer, false);
        assertTrue(RtfLap.isActive(), "a plain dimension of the same server cleared the flag");
        RtfLap.follow(plainServer, false);
        assertFalse(RtfLap.isActive(), "the flag outlived the server that set it");
    }

    private static PeriodicFold skewed(int chunks) {
        return PeriodicFolds.of(
                new FlatShape(ShapeFixtures.loopedBounds(-chunks, chunks, -chunks, chunks), SKEW_CHUNKS, null));
    }

    private static PeriodicFold torus(int chunks) {
        return PeriodicFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-chunks, chunks, -chunks, chunks)));
    }

    private static PeriodicFold cylinder(Direction.Axis loop, int chunks) {
        AxisBounds looped = new AxisBounds.Looped(-chunks, chunks);
        return PeriodicFolds.of(ShapeFixtures.cylinder(loop == Direction.Axis.X
                ? new WorldLoopBounds(looped, AxisBounds.Unbounded.INSTANCE)
                : new WorldLoopBounds(AxisBounds.Unbounded.INSTANCE, looped)));
    }
}
