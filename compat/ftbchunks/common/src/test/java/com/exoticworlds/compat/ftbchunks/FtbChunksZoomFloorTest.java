package com.exoticworlds.compat.ftbchunks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

class FtbChunksZoomFloorTest {
    @Test
    void aCuboidAsksForNoFloor() {
        WorldFold cuboid = MapFolds.cuboid(2, 3, 2);
        assertEquals(0, FtbChunksZoomFloor.zoom(cuboid), "a cuboid floored the zoom");
        assertEquals(0, FtbChunksZoomFloor.coverZoom(cuboid, 2560, 1369), "a cuboid floored the cover zoom");
    }

    @Test
    void keepsTheWorldAtLeast64PixelsWide() {
        assertEquals(32, FtbChunksZoomFloor.zoom(512), "a 512-block world: 512 * 32 / 256 = 64 px");
        assertEquals(16, FtbChunksZoomFloor.zoom(1024), "a 1024-block world: 64 * 256 / 1024 = 16");
        assertEquals(128, FtbChunksZoomFloor.zoom(128), "a 128-block world: 64 * 256 / 128 = 128");
        assertEquals(55, FtbChunksZoomFloor.zoom(300), "a 300-block world: ceil(16384 / 300) = 55");
    }

    @Test
    void takesTheNarrowestLoopedAxis() {
        assertEquals(32, FtbChunksZoomFloor.zoom(torus(1024, 512)), "the 512-block axis sets the floor");
        assertEquals(32, FtbChunksZoomFloor.zoom(cylinder(512)), "an unbounded axis asks for no floor");
    }

    @Test
    void coversTheWindow() {
        assertEquals(685, FtbChunksZoomFloor.coverZoom(512, 1369), "ceil(1369 * 256 / 512) is 685");
        assertEquals(43, FtbChunksZoomFloor.coverZoom(8192, 1369), "ceil(1369 * 256 / 8192) is 43");
        assertEquals(1024, FtbChunksZoomFloor.coverZoom(64, 2560),
                "a floor past FTB Chunks' deepest zoom is not held at 1024");
    }

    @Test
    void readsEachLoopedAxisAgainstItsOwnWindowSide() {
        assertEquals(685, FtbChunksZoomFloor.coverZoom(torus(1024, 512), 2560, 1369),
                "X of 1024 over 2560 px needs 640 and Z of 512 over 1369 px needs 685, the larger holds");
        assertEquals(86, FtbChunksZoomFloor.coverZoom(cylinder(4096), 2560, 1369),
                "a cylinder reads its Z width against the window height alone: ceil(1369 * 256 / 4096) = 86");
    }

    private static WorldFold torus(int widthBlocksX, int widthBlocksZ) {
        return shape(looped(widthBlocksX), looped(widthBlocksZ));
    }

    private static WorldFold cylinder(int widthBlocksZ) {
        return shape(AxisBounds.Unbounded.INSTANCE, looped(widthBlocksZ));
    }

    private static WorldFold shape(AxisBounds x, AxisBounds z) {
        return WorldFolds.of(ShapeFixtures.torus(new WorldLoopBounds(x, z)));
    }

    private static AxisBounds looped(int widthBlocks) {
        return new AxisBounds.Looped(0, widthBlocks / CoordinateConstants.CHUNK_WIDTH_BLOCKS);
    }
}
