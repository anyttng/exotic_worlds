package com.exoticworlds.compat.xaero;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.world.level.ChunkPos;

class XaeroHighlightRefreshTest {
    private static final int CANVAS_TILES = 9;
    private static final WorldFold WORLD = MapFolds.torus(-64, 64);

    @Test
    void aRegionShownPastTheSeamIsAskedForWhereTheCanvasStands() {
        assertEquals(new ChunkPos(1, 0), XaeroHighlightRefresh.regionOnCanvas(WORLD, -2, 0, 12, 0, CANVAS_TILES),
                "tiles 12..20 pass the seam at tile 16, so region -2 shows on a canvas that starts in region 1");
    }

    @Test
    void aRegionShownALapOutIsAskedForWhereTheCanvasStands() {
        assertEquals(new ChunkPos(4, 0), XaeroHighlightRefresh.regionOnCanvas(WORLD, 0, 0, 32, 0, CANVAS_TILES),
                "tile 32 is tile 0 one lap out of a 32-tile world");
    }

    @Test
    void aRegionOffTheCanvasIsAskedForAsItIs() {
        assertEquals(new ChunkPos(-1, 0), XaeroHighlightRefresh.regionOnCanvas(WORLD, -1, 0, 12, 0, CANVAS_TILES),
                "region -1 starts at tile -8, past the last tile the canvas wraps onto");
    }

    @Test
    void aRegionPastASkewedSeamIsFoundWhereTheSkewMovesIt() {
        WorldFold skewed = MapFolds.latticeTorus(-64, 64, 64);
        assertEquals(new ChunkPos(0, 2), XaeroHighlightRefresh.regionOnCanvas(skewed, -2, -2, 0, 16, 1),
                "one Z lap up the skewed world stands 64 chunks sideways, so tile 0 reads tile -16");
    }

    @Test
    void anUnwrappedWorldKeepsTheRegion() {
        assertEquals(new ChunkPos(-2, 0), XaeroHighlightRefresh.regionOnCanvas(null, -2, 0, 12, 0, CANVAS_TILES));
    }
}
