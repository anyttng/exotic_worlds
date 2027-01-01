package com.exoticworlds.compat.embersatlas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.compat.map.WorldCopies;

class ShownCellsTest {
    @Test
    void anExportPastTheEdgeTakesTheRegionsInsideTheWorldOnEveryCopy() {
        ShownCells shown = ShownCells.of(MapFolds.torus(-32, 32), 400, 0, 2000, 100);

        assertTrue(shown.isShowingCell(-1, 0, EmbersAtlasFold.REGION_BLOCKS));
        assertFalse(shown.isShowingCell(1, 0, EmbersAtlasFold.REGION_BLOCKS), "a region past the edge holds no land");
        assertFalse(shown.isShowingCell(0, -1, EmbersAtlasFold.REGION_BLOCKS));
        assertEquals(Set.of(new WorldCopies.Copy(0, 0), new WorldCopies.Copy(1024, 0)),
                Set.copyOf(shown.copiesOfRegion(0, 0)));
    }

    @Test
    void aWorldOffTheGridSharesItsLastRegionWithTheCopyPastIt() {
        ShownCells shown = ShownCells.of(MapFolds.torus(-937, 938), 14900, 0, 15100, 100);

        assertTrue(shown.isShowingCell(29, 0, EmbersAtlasFold.REGION_BLOCKS));
        assertTrue(shown.isShowingCell(-30, 0, EmbersAtlasFold.REGION_BLOCKS));
        assertFalse(shown.isShowingCell(0, 0, EmbersAtlasFold.REGION_BLOCKS));
        assertTrue(shown.isShowingCell(-937, 0, EmbersAtlasFold.CHUNK_BLOCKS));
    }
}
