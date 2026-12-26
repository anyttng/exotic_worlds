package com.exoticworlds.compat.wover;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

record RegionSize(double halfDistance, double subShare) {
    private static final int QUART = 4;
    private static final double HALF_SAME = 0.5;

    interface Cells {
        Object at(double x, double z);
    }

    @SuppressWarnings("ArrayRecordComponent")
    record Window(int blocks, int lines, double[] lineOffsets, int maxDistanceQuarts, int shareStepBlocks) {
    }

    record Sample(Cells cells, Set<?> subBiomes) {
        RegionSize measure(Window window) {
            return new RegionSize(halfDistance(this.cells, window), subShare(this.cells, window, this.subBiomes));
        }
    }

    private static double subShare(Cells cells, Window window, Set<?> subBiomes) {
        if (subBiomes.isEmpty()) {
            return 0.0;
        }

        long subs = 0;
        long samples = 0;
        int half = window.blocks() / 2;
        for (int x = -half; x < half; x += window.shareStepBlocks()) {
            for (int z = -half; z < half; z += window.shareStepBlocks()) {
                samples++;
                subs += subBiomes.contains(cells.at(x, z)) ? 1 : 0;
            }
        }

        return (double) subs / samples;
    }

    private static double halfDistance(Cells cells, Window window) {
        int starts = window.blocks() / QUART;
        List<Line> lines = new ArrayList<>();
        addLines(cells, window, starts, lines);
        addLines((x, z) -> cells.at(z, x), window, starts, lines);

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

    private static void addLines(Cells cells, Window window, int starts, List<Line> lines) {
        double origin = -window.blocks() / 2.0;
        for (double offset : window.lineOffsets()) {
            for (int line = 0; line < window.lines(); line++) {
                double cross = origin + (double) line * window.blocks() / window.lines() + offset;
                lines.add(new Line(cells, origin, cross, starts + window.maxDistanceQuarts()));
            }
        }
    }

    private static final class Line {
        private static final int BATCH_QUARTS = 64;

        private final Cells cells;
        private final double origin;
        private final double cross;
        private final Object[] picks;
        private int sampled;

        Line(Cells cells, double origin, double cross, int quarts) {
            this.cells = cells;
            this.origin = origin;
            this.cross = cross;
            this.picks = new Object[quarts];
        }

        Object[] picksTo(int quarts) {
            if (this.sampled < quarts) {
                int end = Math.min(this.picks.length, quarts + BATCH_QUARTS);
                for (; this.sampled < end; this.sampled++) {
                    this.picks[this.sampled] =
                            this.cells.at(this.origin + (double) this.sampled * QUART, this.cross);
                }
            }

            return this.picks;
        }
    }

    private static long countMatches(List<Line> lines, int starts, int distance) {
        long matches = 0;
        for (Line line : lines) {
            Object[] picks = line.picksTo(starts + distance);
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
