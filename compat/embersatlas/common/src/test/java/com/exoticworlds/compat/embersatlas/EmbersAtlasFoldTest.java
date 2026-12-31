package com.exoticworlds.compat.embersatlas;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.world.level.ChunkPos;

class EmbersAtlasFoldTest {
    private static final int SKEW_CHUNKS = 8;

    private static final WorldFold TINY = MapFolds.torus(-32, 32);
    private static final WorldFold LATTICE = MapFolds.latticeTorus(-32, 32, SKEW_CHUNKS);
    private static final WorldFold OFF_GRID = MapFolds.torus(-937, 938);
    private static final WorldFold CYLINDER = MapFolds.cylinder(-32, 32);

    @Test
    void aRegionALapOutIsStoredWhereItFolds() {
        assertEquals(Set.of(cell(0, -1)), cells(EmbersAtlasFold.regionsAround(TINY, 2, 1, 0)));
        assertEquals(Set.of(cell(0, 1)), cells(EmbersAtlasFold.regionsAround(CYLINDER, 2, 1, 0)));
        assertEquals(Set.of(cell(-1, -1), cell(0, -1)), cells(EmbersAtlasFold.regionsAround(LATTICE, 0, 1, 0)));
    }

    @Test
    void theRegionsAroundAPlayerPastTheEdgeOfAWorldOffTheGridStayFew() {
        Set<ChunkPos> near = cells(EmbersAtlasFold.regionsAround(OFF_GRID, 29, 0, 1));

        assertTrue(near.contains(cell(-30, 0)), "the first region past the edge is missing: " + near);
        assertEquals(15, near.size(), "columns 28 and 29 before the edge, -30, -29 and -28 past it");
    }

    @Test
    void aTileAtTheEdgeOfAWorldOffTheGridReadsAcrossIt() {
        int lastChunkBlocks = 937 * EmbersAtlasFold.CHUNK_BLOCKS;

        assertFalse(EmbersAtlasFold.isTileShadedInsideWorld(OFF_GRID, lastChunkBlocks, 0));
        assertTrue(EmbersAtlasFold.isTileShadedInsideWorld(OFF_GRID, lastChunkBlocks - EmbersAtlasFold.CHUNK_BLOCKS, 0));
        assertTrue(cells(EmbersAtlasFold.regionsShadingAcrossEdge(OFF_GRID, 29, 0)).contains(cell(-30, 0)));
        assertEquals(0, EmbersAtlasFold.regionsShadingAcrossEdge(OFF_GRID, 5, 5).length);
    }

    @Test
    void aLoadedRegionRedrawsTheChunksTouchingItAcrossTheEdge() {
        assertEquals(Set.of(), cells(EmbersAtlasFold.chunksAcrossEdge(OFF_GRID, 5, 5)));
        assertEquals(Set.of(), cells(EmbersAtlasFold.chunksAcrossEdge(OFF_GRID, 40, 5)));

        Set<ChunkPos> across = cells(EmbersAtlasFold.chunksAcrossEdge(OFF_GRID, 29, 0));
        assertEquals(34, across.size(), "32 chunks of the side and both corners: " + across);
        assertTrue(across.stream().allMatch(chunk -> ChunkPositions.getX(chunk) == -937), across.toString());
        assertEquals(Set.of(), across.stream().filter(chunk -> !OFF_GRID.fold(chunk).equals(chunk))
                .collect(Collectors.toSet()));

        assertTrue(cells(EmbersAtlasFold.chunksAcrossEdge(LATTICE, 0, 0))
                .contains(LATTICE.fold(new ChunkPos(3, 32))));
    }

    @Test
    void theDrawingCentersReachTheLandOnBothSidesOfTheEdge() {
        List<ChunkPos> centers = EmbersAtlasFold.canonicalCenters(OFF_GRID, 940, 0, 16);

        assertEquals(List.of(new ChunkPos(-935, 0), new ChunkPos(940, 0)), centers);
        assertEquals(List.of(new ChunkPos(4, 4)), EmbersAtlasFold.canonicalCenters(null, 4, 4, 128));
        assertEquals(LATTICE.fold(new ChunkPos(3, 33)), EmbersAtlasFold.canonicalCenters(LATTICE, 3, 33, 4).get(0));
    }

    @Test
    void theChunksOfARegionOutsideTheWorldCountAsHeld() {
        long[] held = EmbersAtlasFold.withOutsideHeld(OFF_GRID, 29, 0, new long[16]);

        assertEquals(32 * 22, Arrays.stream(held).map(Long::bitCount).sum(), "chunks 938..959 are outside");
        assertEquals(0L, held[0] & (1L << 10) - 1, "chunks 928..937 are inside");
        assertArrayEquals(new long[16], EmbersAtlasFold.withOutsideHeld(OFF_GRID, 5, 5, new long[16]));
    }

    @Test
    void aRegionAcrossTheEdgeIsMeasuredToItsNearCopy() {
        long firstRegion = ChunkPositions.pack(-1, 0);

        assertEquals(256.0 * 256.0, EmbersAtlasFold.sqrDistanceToRegionBlocks(TINY, 512.0, 256.0, firstRegion), 1.0E-6);
        assertEquals(new ChunkPos(-30, 0),
                EmbersAtlasFold.nearestRegion(OFF_GRID, ChunkPositions.pack(-30, 0), 29, 0),
                "region 29 one lap west covers the same blocks as region -30");
    }

    @Test
    void theStoredColumnKeepsItsPlaceInsideTheChunk() {
        assertEquals(31 * 16 + 5, EmbersAtlasFold.localBlockInChunk(-1, 37));
        assertEquals(31 * 32 + 1, EmbersAtlasFold.tileOf(new ChunkPos(33, -1)));
    }

    @Test
    void aRegionQuadEndsWhereTheWorldDoes() {
        WorldCopies.Piece piece = new WorldCopies.Piece(WorldCopies.IDENTITY, 14000, 0, 15008, 700);

        assertEquals(new RegionQuad(0, 0, 160, 512), RegionQuad.of(piece, 29, 0));
        assertEquals(new RegionQuad(176, 0, 512, 512), RegionQuad.of(piece, 27, 0));
        RegionQuad cut = RegionQuad.of(piece, 29, 0);
        assertEquals(160.0F / 512.0F, cut.textureU(1.0F, false));
        assertEquals(159.5F / 512.0F, cut.textureU(1.0F, true));
        assertEquals(0.0F, cut.textureU(0.0F, true));
        assertEquals(1.0F, cut.textureV(1.0F, true));
    }

    @Test
    void theNearRegionsFollowThePlayer() {
        NearRegions near = new NearRegions(1);

        assertTrue(near.isNear(OFF_GRID, 29, 0, -30, 0));
        assertFalse(near.isNear(OFF_GRID, 5, 0, -30, 0));
        assertFalse(near.isNear(null, 29, 0, -30, 0));
    }

    private static ChunkPos cell(int regionX, int regionZ) {
        return new ChunkPos(regionX, regionZ);
    }

    private static Set<ChunkPos> cells(long[] keys) {
        return Arrays.stream(keys).mapToObj(ChunkPositions::unpack).collect(Collectors.toSet());
    }
}
