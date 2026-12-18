package com.exoticworlds.compat.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

class OpenSimplexStandInTest {
    private static final long SEED = 0x900L;

    private static final int FIELDS = 16;

    private static final int LINES = 32;

    private static final int LINE_SAMPLES = 20000;

    private static final double PERIOD_TOLERANCE = 1.0E-9;

    private static final double ROW_MIDDLE = 0.5;

    private static final double FLIP_STEP = 0.05;

    @Test
    void aClosedPeriodRepeatsInThreeDimensions() {
        OpenSimplexStandIn noise = new OpenSimplexStandIn(SEED);
        double[] periods = {1.0, 7.0, 21.0, 110.0};
        for (double xPeriod : periods) {
            for (double zPeriod : periods) {
                for (double x = -3.0; x < 3.0; x += 0.37) {
                    for (double z = -3.0; z < 3.0; z += 0.41) {
                        double y = x * z;
                        double here = noise.eval(x, y, z, xPeriod, zPeriod);
                        assertEquals(here, noise.eval(x + xPeriod, y, z, xPeriod, zPeriod), PERIOD_TOLERANCE,
                                "x period " + xPeriod + " at " + x + ", " + y + ", " + z);
                        assertEquals(here, noise.eval(x, y, z + zPeriod, xPeriod, zPeriod), PERIOD_TOLERANCE,
                                "z period " + zPeriod + " at " + x + ", " + y + ", " + z);
                    }
                }
            }
        }
    }

    @Test
    void aClosedPeriodNeverWidensTheThreeDimensionalFeature() {
        double[] periods = {0.5, 1.0, 2.5, 8.0, 110.0};
        for (double period : periods) {
            long cells = OpenSimplexStandIn.cells(period, OpenSimplexStandIn.RATE_3D);
            assertTrue(cells >= period * OpenSimplexStandIn.RATE_3D - PERIOD_TOLERANCE,
                    cells + " lattice cells over a period of " + period);
        }
    }

    @Test
    void theZeroSetCrossesALatticeRowNoMoreOftenThanALineBetweenRows() {
        Random random = new Random(SEED);
        long rowFlips = 0;
        long betweenFlips = 0;
        long pairs = 0;
        for (int field = 0; field < FIELDS; field++) {
            long seed = random.nextLong();
            OpenSimplexStandIn noise = new OpenSimplexStandIn(seed);
            double zo = new PerlinNoise(new WorldgenRandom(new LegacyRandomSource(seed))).offsetZ;
            for (int row = 0; row < LINES; row++) {
                double onRow = (row - zo) / OpenSimplexStandIn.RATE;
                double betweenRows = (row + ROW_MIDDLE - zo) / OpenSimplexStandIn.RATE;
                for (int sample = 0; sample < LINE_SAMPLES; sample++) {
                    double x = sample * FLIP_STEP;
                    pairs++;
                    rowFlips += flips(noise, x, onRow) ? 1 : 0;
                    betweenFlips += flips(noise, x, betweenRows) ? 1 : 0;
                }
            }
        }

        double ratio = (double) rowFlips / betweenFlips;
        assertTrue(ratio <= 1.0, "the zero set crosses a lattice row on "
                + rowFlips + " of " + pairs + " steps and a line between rows on " + betweenFlips + ": ratio " + ratio);
    }

    private static boolean flips(OpenSimplexStandIn noise, double x, double z) {
        double before = noise.eval(x, z - FLIP_STEP, OpenSimplexStandIn.UNBOUNDED, OpenSimplexStandIn.UNBOUNDED);
        double after = noise.eval(x, z + FLIP_STEP, OpenSimplexStandIn.UNBOUNDED, OpenSimplexStandIn.UNBOUNDED);
        return (before > 0.0) != (after > 0.0);
    }

    @Test
    void aClosedPeriodRepeatsOnBothAxes() {
        OpenSimplexStandIn noise = new OpenSimplexStandIn(SEED);
        double[] periods = {1.0, 7.0, 8.0, 21.0, 110.0};
        for (double xPeriod : periods) {
            for (double zPeriod : periods) {
                for (double x = -3.0; x < 3.0; x += 0.37) {
                    for (double z = -3.0; z < 3.0; z += 0.41) {
                        double here = noise.eval(x, z, xPeriod, zPeriod);
                        assertEquals(here, noise.eval(x + xPeriod, z, xPeriod, zPeriod), PERIOD_TOLERANCE,
                                "x period " + xPeriod + " at " + x + ", " + z);
                        assertEquals(here, noise.eval(x, z + zPeriod, xPeriod, zPeriod), PERIOD_TOLERANCE,
                                "z period " + zPeriod + " at " + x + ", " + z);
                    }
                }
            }
        }
    }

    @Test
    void aClosedPeriodNeverWidensTheFeature() {
        double[] periods = {0.5, 1.0, 2.5, 8.0, 110.0};
        for (double period : periods) {
            long cells = OpenSimplexStandIn.cells(period, OpenSimplexStandIn.RATE);
            assertTrue(cells >= period * OpenSimplexStandIn.RATE - PERIOD_TOLERANCE,
                    cells + " lattice cells over a period of " + period);
        }
    }
}
