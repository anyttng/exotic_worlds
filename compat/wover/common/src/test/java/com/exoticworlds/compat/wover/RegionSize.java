package com.exoticworlds.compat.wover;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

record RegionSize(double halfDistance, double subShare) {
    private static final int QUART = 4;
    private static final double HALF_SAME = 0.5;

    interface Cells {
        Object at(double x, double z);
    }

    @SuppressWarnings("ArrayRecordComponent")
    record Window(int blocks, int lines, double[] lineOffsets, int maxDistanceQuarts, int shareStepBlocks) {
    }

    record Sample(Cells cells, Predicate<Object> isSubBiome) {
        RegionSize measure(Window window) {
            return new RegionSize(halfDistance(this.cells, window), subShare(this.cells, window, this.isSubBiome));
        }
    }

    private static double subShare(Cells cells, Window window, Predicate<Object> isSubBiome) {
        long subs = 0;
        long samples = 0;
        int half = window.blocks() / 2;
        for (int x = -half; x < half; x += window.shareStepBlocks()) {
            for (int z = -half; z < half; z += window.shareStepBlocks()) {
                samples++;
                subs += isSubBiome.test(cells.at(x, z)) ? 1 : 0;
            }
        }

        return (double) subs / samples;
    }

    private static double halfDistance(Cells cells, Window window) {
        int starts = window.blocks() / QUART;
        List<Object[]> lines = new ArrayList<>();
        sampleLines(cells, window, starts, lines);
        sampleLines((x, z) -> cells.at(z, x), window, starts, lines);

        long compared = (long) starts * lines.size();
        double before = 1.0;
        for (int distance = 1; distance <= window.maxDistanceQuarts(); distance++) {
            double share = (double) countMatches(lines, starts, distance) / compared;
            if (share <= HALF_SAME) {
                return distance - 1 + (before - HALF_SAME) / (before - share);
            }

            before = share;
        }

        return Double.NaN;
    }

    private static void sampleLines(Cells cells, Window window, int starts, List<Object[]> lines) {
        double origin = -window.blocks() / 2.0;
        for (double offset : window.lineOffsets()) {
            for (int line = 0; line < window.lines(); line++) {
                double cross = origin + (double) line * window.blocks() / window.lines() + offset;
                Object[] picks = new Object[starts + window.maxDistanceQuarts()];
                for (int quart = 0; quart < picks.length; quart++) {
                    picks[quart] = cells.at(origin + (double) quart * QUART, cross);
                }

                lines.add(picks);
            }
        }
    }

    private static long countMatches(List<Object[]> lines, int starts, int distance) {
        long matches = 0;
        for (Object[] picks : lines) {
            for (int start = 0; start < starts; start++) {
                if (picks[start].equals(picks[start + distance])) {
                    matches++;
                }
            }
        }

        return matches;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "half at %.2f quarts", this.halfDistance);
    }
}
