package com.exoticworlds.compat.ftbchunks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.world.level.ChunkPos;

import dev.ftb.mods.ftblibrary.math.XZ;

class FtbChunksCopiesTest {
    private static final int SKEW_CHUNKS = 8;

    private static final WorldFold SMALL = MapFolds.torus(0, 32);
    private static final WorldFold CYLINDER = MapFolds.cylinder(0, 32);
    private static final WorldFold LATTICE = MapFolds.latticeTorus(0, 32, SKEW_CHUNKS);

    @Test
    void aPlayerALapOutComesBackBesideTheSelection() {
        assertEquals(new ChunkPos(15, 3),
                FtbChunksCopies.nearestChunk(SMALL, new ChunkPos(14, 3), new ChunkPos(47, 3)),
                "chunk 47 is chunk 15 one lap out of a 32-chunk world, and 15 is what sits beside 14");
        ChunkPos beside = new ChunkPos(15, 3);
        assertSame(beside, FtbChunksCopies.nearestChunk(SMALL, new ChunkPos(14, 3), beside),
                "a chunk already nearest the reference was rebuilt");
    }

    @Test
    void theCopyAcrossTheSeamIsTheNearOne() {
        assertEquals(new ChunkPos(-17, 3),
                FtbChunksCopies.nearestChunk(SMALL, new ChunkPos(-16, 3), new ChunkPos(15, 3)),
                "chunk 15 is one chunk west of chunk -16 through the seam, so it reads as -17 beside it");
    }

    @Test
    void aPlayerPastASkewedSeamComesBackMovedSideways() {
        assertEquals(new ChunkPos(6, 34),
                FtbChunksCopies.nearestChunk(LATTICE, new ChunkPos(5, 33), new ChunkPos(30, 2)),
                "chunk (30, 2) one Z lap up sits 8 chunks east, at (6, 34) beside the selection, not at (-2, 34)");
    }

    @Test
    void anAxisThatDoesNotLoopKeepsTheChunk() {
        assertEquals(new ChunkPos(3, 47),
                FtbChunksCopies.nearestChunk(CYLINDER, new ChunkPos(3, 14), new ChunkPos(3, 47)),
                "an unbounded axis has no other copy to come back from");
        ChunkPos chunk = new ChunkPos(47, 3);
        assertSame(chunk, FtbChunksCopies.nearestChunk(null, new ChunkPos(14, 3), chunk),
                "an unwrapped world rebuilt the chunk");
    }

    @Test
    void aRegionInsideTheWorldIsItself() {
        assertEquals(Set.of(XZ.of(0, 0)), FtbChunksCopies.canonicalRegions(MapFolds.torus(0, 64), 0, 0),
                "chunks 0..31 of a 64-chunk world are region 0");
        assertEquals(Set.of(XZ.of(1, 1)), FtbChunksCopies.canonicalRegions(MapFolds.torus(0, 64), 1, 1),
                "chunks 32..63 of a 64-chunk world are region 1");
    }

    @Test
    void aRegionAWholeLapOutFoldsOntoTheOneItMirrors() {
        assertEquals(Set.of(XZ.of(0, 1)), FtbChunksCopies.canonicalRegions(MapFolds.torus(0, 64), 2, 1),
                "chunks 64..95 wrap onto 0..31");
        assertEquals(Set.of(XZ.of(1, 1)), FtbChunksCopies.canonicalRegions(MapFolds.torus(0, 64), -1, 1),
                "chunks -32..-1 wrap onto 32..63");
    }

    @Test
    void aRegionSplitsWhereTheWorldIsNotAWholeNumberOfRegions() {
        assertEquals(Set.of(XZ.of(1, 0), XZ.of(0, 0)), FtbChunksCopies.canonicalRegions(MapFolds.torus(0, 48), 1, 0),
                "a 48-chunk world leaves chunks 32..47 in region 1 and wraps 48..63 onto region 0");
        assertEquals(Set.of(XZ.of(0, 0)), FtbChunksCopies.canonicalRegions(MapFolds.torus(0, 48), 0, 0),
                "chunks 0..31 of a 48-chunk world stay in region 0");
    }

    @Test
    void aRegionPastASkewedSeamFoldsMovedSideways() {
        assertEquals(Set.of(XZ.of(1, 0), XZ.of(0, 0)),
                FtbChunksCopies.canonicalRegions(MapFolds.latticeTorus(0, 64, SKEW_CHUNKS), 0, 2),
                "one Z lap up a 64-chunk world moves 8 chunks west, so the region's first 8 columns land in region 1");
    }

    @Test
    void anAxisThatDoesNotLoopKeepsTheRegion() {
        assertEquals(Set.of(XZ.of(0, 7)), FtbChunksCopies.canonicalRegions(CYLINDER, 0, 7),
                "an unbounded axis has nothing to fold onto");
        assertEquals(Set.of(XZ.of(7, 3)), FtbChunksCopies.canonicalRegions(null, 7, 3),
                "an unwrapped world has nothing to fold onto");
    }
}
