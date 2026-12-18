package com.exoticworlds.compat.wover;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.RandomSupport;

final class LapSites {
    record Site(int x, int z) {
    }

    private static final long X_SALT = 0x9E3779B97F4A7C15L;

    private static final long Z_SALT = 0xC2B2AE3D27D4EB4FL;

    private static final double HALF = 0.5;

    private static final long JITTER_MASK = 0xFFFFL;

    private static final double JITTER_SCALE = 1.0 / JITTER_MASK;

    private static final int Z_JITTER_SHIFT = 16;

    private final LapGrid grid;

    private final boolean areRowsShifted;

    private final double jitter;

    private final long seed;

    private final int columnReach;

    private final int rowReach;

    LapSites(LapGrid grid, boolean areRowsShifted, double jitter, long seed) {
        this.grid = grid;
        this.areRowsShifted = areRowsShifted;
        this.jitter = jitter;
        this.seed = seed;
        double xBlocks = grid.x().latticeBlocks();
        double zBlocks = grid.z().latticeBlocks();
        double roundedReachBlocks = Math.hypot((HALF + jitter) * xBlocks, (HALF + jitter) * zBlocks);
        this.columnReach = reachOf(roundedReachBlocks, xBlocks);
        this.rowReach = reachOf(roundedReachBlocks, zBlocks);
    }

    Site nearest(double u, double v) {
        LapAxis x = this.grid.x();
        LapAxis z = this.grid.z();
        int row = Mth.floor(v + HALF);
        int bestX = 0;
        int bestZ = 0;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (int rowStep = 0; rowStep <= 2 * this.rowReach; rowStep++) {
            int j = row + outward(rowStep);
            double rowGap = gapOf(j - v) * z.latticeBlocks();
            if (rowGap * rowGap >= bestDistance) {
                continue;
            }

            double shift = rowShift(j);
            int column = Mth.floor(u - shift + HALF);
            int siteZ = z.wrapCell(j);
            for (int columnStep = 0; columnStep <= 2 * this.columnReach; columnStep++) {
                int i = column + outward(columnStep);
                int siteX = x.wrapCell(i);
                long hash = hash(siteX, siteZ);
                double du = (i + shift + jitterOf(hash) - u) * x.latticeBlocks();
                double dv = (j + jitterOf(hash >>> Z_JITTER_SHIFT) - v) * z.latticeBlocks();
                double distance = du * du + dv * dv;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    bestX = siteX;
                    bestZ = siteZ;
                }
            }
        }

        return new Site(bestX, bestZ);
    }

    long seedOf(Site site) {
        return hash(site.x(), site.z());
    }

    private int reachOf(double roundedReachBlocks, double cellBlocks) {
        return Math.max(0, Mth.ceil(roundedReachBlocks / cellBlocks - HALF + this.jitter));
    }

    private double gapOf(double cells) {
        return Math.max(0.0, Math.abs(cells) - this.jitter);
    }

    private static int outward(int step) {
        int offset = (step + 1) >> 1;
        return (step & 1) == 1 ? -offset : offset;
    }

    private double rowShift(int row) {
        return this.areRowsShifted && (row & 1) == 1 ? HALF : 0.0;
    }

    private double jitterOf(long bits) {
        return ((bits & JITTER_MASK) * JITTER_SCALE - HALF) * 2.0 * this.jitter;
    }

    private long hash(int siteX, int siteZ) {
        return RandomSupport.mixStafford13(RandomSupport.mixStafford13(this.seed ^ siteX * X_SALT) ^ siteZ * Z_SALT);
    }
}
