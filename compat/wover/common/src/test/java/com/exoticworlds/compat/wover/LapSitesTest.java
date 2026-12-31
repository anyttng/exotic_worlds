package com.exoticworlds.compat.wover;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

class LapSitesTest {
    private static final long SEED = 0x900L;

    private static final double CELL_BLOCKS = 100.0;

    private static final double FULL_JITTER = 0.5;

    private static final double SQUARE_JITTER = 0.15;

    private static final double NARROW_ROWS = 0.58;

    private static final int SPAN_CELLS = 6;

    private static final int SAMPLES_PER_CELL = 12;

    private static final double SAMPLE_PHASE = 0.37;

    private record Point(double u, double v) {
        Point midpoint(Point other) {
            return new Point((this.u + other.u) / 2.0, (this.v + other.v) / 2.0);
        }
    }

    @Test
    void hexSitesWithFullJitterOwnConvexRegions() {
        assertConvexRegions(sites(HexLapMap.ROW_HEIGHT, true, FULL_JITTER));
    }

    @Test
    void sitesOnNarrowRowsOwnConvexRegions() {
        assertConvexRegions(sites(NARROW_ROWS, true, FULL_JITTER));
    }

    @Test
    void squareSitesOwnConvexRegions() {
        assertConvexRegions(sites(1.0, false, SQUARE_JITTER));
    }

    private static LapSites sites(double rowHeight, boolean areRowsShifted, double jitter) {
        LapGrid grid = LapGrid.fit(PeriodicFold.require(WorldFolds.NOOP).getBlockLattice(), CELL_BLOCKS,
                CELL_BLOCKS * rowHeight, false);
        return new LapSites(grid, areRowsShifted, jitter, SEED);
    }

    private static void assertConvexRegions(LapSites sites) {
        Map<LapSites.Site, List<Point>> regions = new HashMap<>();
        int samples = SPAN_CELLS * SAMPLES_PER_CELL;
        for (int a = 0; a < samples; a++) {
            for (int b = 0; b < samples; b++) {
                Point point = new Point((a + SAMPLE_PHASE) / SAMPLES_PER_CELL, (b + SAMPLE_PHASE) / SAMPLES_PER_CELL);
                regions.computeIfAbsent(sites.nearest(point.u(), point.v()), site -> new ArrayList<>()).add(point);
            }
        }

        regions.forEach((site, points) -> assertMidpointsInside(sites, site, points));
    }

    private static void assertMidpointsInside(LapSites sites, LapSites.Site site, List<Point> points) {
        for (int first = 0; first < points.size(); first++) {
            for (int second = first + 1; second < points.size(); second++) {
                Point middle = points.get(first).midpoint(points.get(second));
                assertEquals(site, sites.nearest(middle.u(), middle.v()), () -> "midpoint " + middle);
            }
        }
    }
}
