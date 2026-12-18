package com.exoticworlds.compat.journeymap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Rectangle2D;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

class JourneyMapFoldGridRegionsTest {
    private static final WorldFold ON_GRID = MapFolds.torus(-64, 64);
    private static final WorldFold OFF_GRID = MapFolds.torus(-937, 938);

    @Test
    void anUnshapedWorldKeepsTheGridsOwnRegions() {
        assertEquals(row(0, -2, -1, 0, 1, 2, 3), regions(JourneyMapFold.gridRegions(null, -2, 0, 3, 0)));
    }

    @Test
    void aGridInsideTheWorldKeepsItsOwnRegions() {
        assertEquals(row(0, 0, 1, 2), regions(JourneyMapFold.gridRegions(OFF_GRID, 0, 0, 2, 0)));
    }

    @Test
    void aGridPastTheSeamOnTheRegionGridFoldsOntoTheFarEdge() {
        assertEquals(row(0, -2, 1), regions(JourneyMapFold.gridRegions(ON_GRID, 1, 0, 2, 0)),
                "raw region 2 is chunks 64..95, which fold to -64..-33, region -2");
    }

    @Test
    void aGridPastTheSeamOffTheRegionGridTakesEveryRegionItsChunksFoldInto() {
        assertEquals(row(0, -30, -29, -28, 29), regions(JourneyMapFold.gridRegions(OFF_GRID, 29, 0, 30, 0)),
                "chunks 938..991 lie past the +X edge at 938 and fold to -937..-884, regions -30..-28");
    }

    @Test
    void aGridWhollyPastTheMinEdgeShiftsByOneWidth() {
        assertEquals(row(0, 26, 27, 28), regions(JourneyMapFold.gridRegions(OFF_GRID, -32, 0, -31, 0)),
                "chunks -1024..-961 fold to 851..914");
    }

    @Test
    void aGridWiderThanTheWorldTakesEveryRegionOnce() {
        assertEquals(row(0, -2, -1, 0, 1), regions(JourneyMapFold.gridRegions(ON_GRID, -3, 0, 2, 0)));
    }

    @Test
    void aGridPastALatticeSeamFoldsOntoTheRegionTheSkewMovesItTo() {
        assertEquals(Set.of(ChunkPositions.pack(-1, -2)),
                regions(JourneyMapFold.gridRegions(MapFolds.latticeTorus(-64, 64, 32), 0, 2, 0, 2)),
                "raw region (0, 2) lies one Z lap up and 512 blocks over, so it folds onto (-1, -2), not (0, -2)");
    }

    @Test
    void anUnboundedAxisShowsOnlyTheRegionsInsideTheBounds() {
        assertTrue(JourneyMapFold.isRegionInView(null, bounds(0.0, 0.0, 4.0, 1.0), 3, 0));
        assertFalse(JourneyMapFold.isRegionInView(null, bounds(0.0, 0.0, 4.0, 1.0), 4, 0),
                "the bounds' max is exclusive");
    }

    @Test
    void aTileWhoseCopyMeetsTheBoundsIsShown() {
        assertTrue(JourneyMapFold.isRegionInView(OFF_GRID, bounds(25.0, -1.0, 36.0, 1.0), -30, 0),
                "region -30 is blocks -15360..-14849, its copy one world over 14640..15151 lies inside 12800..18431");
        assertTrue(JourneyMapFold.isRegionInView(OFF_GRID, bounds(25.0, -1.0, 36.0, 1.0), 26, 0));
    }

    @Test
    void aTileNoCopyOfWhichMeetsTheBoundsIsHidden() {
        assertFalse(JourneyMapFold.isRegionInView(OFF_GRID, bounds(25.0, -1.0, 36.0, 1.0), 0, 0),
                "region 0's copies sit at 0 and at 30000 blocks, both outside 12800..18431");
    }

    @Test
    void aLatticeTileIsShownWhereTheSkewedRowPutsIt() {
        WorldFold lattice = MapFolds.latticeTorus(-64, 64, 32);
        assertTrue(JourneyMapFold.isRegionInView(lattice, bounds(0.0, 2.0, 1.0, 3.0), -1, -2),
                "region (-1, -2) one Z lap up and 512 blocks over sits on raw region (0, 2)");
        assertFalse(JourneyMapFold.isRegionInView(lattice, bounds(0.0, 2.0, 1.0, 3.0), 0, -2),
                "region (0, -2) was shown where only an unskewed copy would put it");
    }

    @Test
    void aGridPastTheSeamAddsOnlyTheFarSideRegionsJourneyMapHasOnDisk() {
        Set<String> files = Set.of("-2,0.png", "-2,1.png", "0,0.png", "-2,5.png");
        assertEquals(Set.of(ChunkPositions.pack(-2, 0), ChunkPositions.pack(-2, 1)),
                regions(JourneyMapFold.farSideRegions(ON_GRID, files, 1, 0, 3)),
                "raw region 2 folds onto -2, the one column JourneyMap's own walk misses; region 0 it walked");
    }

    @Test
    void aGridInsideTheWorldAddsNothing() {
        Set<String> files = Set.of("-1,0.png", "0,0.png", "1,1.png");
        assertEquals(0, JourneyMapFold.farSideRegions(ON_GRID, files, 0, 0, 3).length);
    }

    @Test
    void anUnshapedWorldAddsNothing() {
        assertEquals(0, JourneyMapFold.farSideRegions(null, Set.of("-2,0.png"), 1, 0, 3).length);
    }

    private static Rectangle2D bounds(double minX, double minZ, double maxX, double maxZ) {
        Rectangle2D bounds = new Rectangle2D.Double();
        bounds.setFrameFromDiagonal(minX, minZ, maxX, maxZ);
        return bounds;
    }

    private static Set<Long> regions(long[] packed) {
        Set<Long> regions = new HashSet<>();
        for (long region : packed) {
            regions.add(region);
        }

        return regions;
    }

    private static Set<Long> row(int z, int... xs) {
        Set<Long> regions = new HashSet<>();
        for (int x : xs) {
            regions.add(ChunkPositions.pack(x, z));
        }

        return regions;
    }
}
