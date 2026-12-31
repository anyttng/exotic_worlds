package com.exoticworlds.compat.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import java.util.Random;

import org.betterx.wover.math.api.noise.OpenSimplexNoise;
import org.junit.jupiter.api.Test;

class OpenSimplexQuantilesTest {
    private static final long SHARE_SEED = 0x938L;

    private static final int FIELDS = 16;

    private static final int SHARE_SAMPLES_PER_FIELD = 20000;

    private static final double ORIGIN_SPREAD = 1.0E4;

    private static final double TABLE_ROUNDING = 5.0E-5;

    private static final double[] SURFACE_THRESHOLDS = {0.0, 0.15, 0.3, 0.4, 0.5, 0.6};

    private static final double SHARE_TOLERANCE = 0.005;

    @Test
    void theMatchedStandInPassesEachSurfaceThresholdAsOftenAsOpenSimplex() {
        Random random = new Random(SHARE_SEED);
        long[][] above = new long[2][SURFACE_THRESHOLDS.length];
        long[][] above3d = new long[2][SURFACE_THRESHOLDS.length];
        long samples = 0;
        for (int field = 0; field < FIELDS; field++) {
            OpenSimplexNoise reference = new OpenSimplexNoise(random.nextLong());
            OpenSimplexStandIn candidate = new OpenSimplexStandIn(random.nextLong());
            for (int sample = 0; sample < SHARE_SAMPLES_PER_FIELD; sample++, samples++) {
                double x = random.nextDouble() * ORIGIN_SPREAD;
                double y = random.nextDouble() * ORIGIN_SPREAD;
                double z = random.nextDouble() * ORIGIN_SPREAD;
                count(above[0], reference.eval(x, z));
                count(above[1], OpenSimplexQuantiles.matched(
                        candidate.eval(x, z, OpenSimplexStandIn.UNBOUNDED, OpenSimplexStandIn.UNBOUNDED)));
                count(above3d[0], reference.eval(x, y, z));
                count(above3d[1], OpenSimplexQuantiles.matched3d(
                        candidate.eval(x, y, z, OpenSimplexStandIn.UNBOUNDED, OpenSimplexStandIn.UNBOUNDED)));
            }
        }

        StringBuilder readings = new StringBuilder("share above threshold, matched stand-in / OpenSimplex");
        for (int t = 0; t < SURFACE_THRESHOLDS.length; t++) {
            readings.append(String.format(Locale.ROOT, "; %.2f: 2D %.4f / %.4f, 3D %.4f / %.4f",
                    SURFACE_THRESHOLDS[t], (double) above[1][t] / samples, (double) above[0][t] / samples,
                    (double) above3d[1][t] / samples, (double) above3d[0][t] / samples));
        }

        for (int t = 0; t < SURFACE_THRESHOLDS.length; t++) {
            assertEquals((double) above[0][t] / samples, (double) above[1][t] / samples, SHARE_TOLERANCE,
                    readings.toString());
            assertEquals((double) above3d[0][t] / samples, (double) above3d[1][t] / samples, SHARE_TOLERANCE,
                    readings.toString());
        }
    }

    @Test
    void theMatchKeepsTheSignAndTheOrder() {
        double previous = OpenSimplexQuantiles.matched(-2.0);
        for (double value = -2.0; value <= 2.0; value += 0.001) {
            double matched = OpenSimplexQuantiles.matched(value);
            assertEquals(Math.signum(value), Math.signum(matched), "sign at " + value);
            assertTrue(matched >= previous, "order at " + value);
            assertEquals(-matched, OpenSimplexQuantiles.matched(-value), TABLE_ROUNDING, "symmetry at " + value);
            previous = matched;
        }
    }

    private static void count(long[] above, double value) {
        for (int t = 0; t < SURFACE_THRESHOLDS.length; t++) {
            if (value > SURFACE_THRESHOLDS[t]) {
                above[t]++;
            }
        }
    }
}
