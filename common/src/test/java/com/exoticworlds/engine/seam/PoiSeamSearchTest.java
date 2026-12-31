package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.core.world.CoordinateConstants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

class PoiSeamSearchTest {
    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(64)));
    private static final WorldFold NARROW = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(4)));
    private static final int[] CUBOID_RADII = {1, 2, 5};
    private static final int ROW_FROM_CORNER = 3;

    @Test
    void aSquareAcrossTheSeamWalksTheFoldedChunks() {
        Set<ChunkPos> chunks = PoiSeamSearch.chunksAround(TORUS, new ChunkPos(31, 0), 1)
                .collect(Collectors.toSet());

        assertEquals(9, chunks.size());
        assertTrue(chunks.contains(new ChunkPos(-32, 0)));
        assertFalse(chunks.contains(new ChunkPos(32, 0)));
    }

    @Test
    void aSquareWiderThanTheWorldWalksEachChunkOnce() {
        List<ChunkPos> chunks = PoiSeamSearch.chunksAround(NARROW, new ChunkPos(0, 0), 3).toList();

        assertEquals(16, chunks.size());
        assertEquals(16, Set.copyOf(chunks).size());
    }

    @Test
    void aRecordPastTheSeamSitsInTheSquareByItsNearestCopy() {
        BlockPos center = new BlockPos(500, 64, 0);
        BlockPos pastTheSeam = new BlockPos(-500, 64, 0);

        assertTrue(PoiSeamSearch.isWithinSquare(TORUS, center, 30, pastTheSeam));
        assertFalse(PoiSeamSearch.isWithinSquare(TORUS, center, 20, pastTheSeam));
    }

    @Test
    void theNearestRecordIsMeasuredThroughTheSeam() {
        BlockPos center = new BlockPos(500, 64, 0);
        BlockPos pastTheSeam = new BlockPos(-500, 64, 0);
        BlockPos origin = new BlockPos(0, 64, 0);

        assertEquals(pastTheSeam, List.of(origin, pastTheSeam).stream()
                .min(PoiSeamSearch.byDistance(TORUS, center))
                .orElseThrow());
    }

    @Test
    void aSquareOnACuboidWalksEachChunkOnce() {
        for (CuboidAtlas atlas : CuboidFixtures.atlases()) {
            WorldFold fold = CuboidFixtures.cuboidFold(atlas);
            for (CuboidFace face : atlas.faces()) {
                for (ChunkPos center : chunksOf(face)) {
                    for (int radius : CUBOID_RADII) {
                        assertWalksEachChunkOnce(fold, center, radius);
                    }
                }
            }
        }
    }

    @Test
    void aSquareWiderThanTheCuboidWalksEachChunkOnce() {
        for (CuboidAtlas atlas : CuboidFixtures.atlases()) {
            CuboidFace front = CuboidFixtures.face(atlas, CuboidFace.Side.FRONT);

            assertWalksEachChunkOnce(CuboidFixtures.cuboidFold(atlas), chunksOf(front).getFirst(),
                    netSpanChunks(atlas));
        }
    }

    @Test
    void aSquareAcrossATurnedEdgeWalksTheChunksOfTheFaceBehindIt() {
        CuboidAtlas[] atlases = CuboidFixtures.atlases();
        CuboidAtlas atlas = atlases[atlases.length - 1];
        CuboidFace top = CuboidFixtures.face(atlas, CuboidFace.Side.TOP);
        ChunkPos center = new ChunkPos(top.minBlockX() / CoordinateConstants.CHUNK_WIDTH_BLOCKS,
                top.minBlockZ() / CoordinateConstants.CHUNK_WIDTH_BLOCKS + ROW_FROM_CORNER);

        List<ChunkPos> chunks = PoiSeamSearch.chunksAround(CuboidFixtures.cuboidFold(atlas), center, 1).toList();

        assertEquals(9, Set.copyOf(chunks).size());
        assertEquals(3, chunks.stream()
                .filter(chunk -> sideOf(atlas, chunk) == CuboidFace.Side.WEST)
                .count());
        assertEquals(6, chunks.stream()
                .filter(chunk -> sideOf(atlas, chunk) == CuboidFace.Side.TOP)
                .count());
    }

    private static void assertWalksEachChunkOnce(WorldFold fold, ChunkPos center, int radius) {
        List<ChunkPos> chunks = PoiSeamSearch.chunksAround(fold, center, radius).toList();

        assertEquals(chunks.size(), Set.copyOf(chunks).size(),
                () -> "a chunk is walked twice around " + center + " at radius " + radius);
    }

    private static int netSpanChunks(CuboidAtlas atlas) {
        int minX = atlas.faces().stream().mapToInt(CuboidFace::minBlockX).min().orElseThrow();
        int minZ = atlas.faces().stream().mapToInt(CuboidFace::minBlockZ).min().orElseThrow();
        int endX = atlas.faces().stream().mapToInt(face -> face.minBlockX() + face.widthBlocks()).max().orElseThrow();
        int endZ = atlas.faces().stream().mapToInt(face -> face.minBlockZ() + face.depthBlocks()).max().orElseThrow();
        return Math.max(endX - minX, endZ - minZ) / CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    }

    private static List<ChunkPos> chunksOf(CuboidFace face) {
        List<ChunkPos> chunks = new ArrayList<>();
        for (int x = 0; x < face.widthBlocks(); x += CoordinateConstants.CHUNK_WIDTH_BLOCKS) {
            for (int z = 0; z < face.depthBlocks(); z += CoordinateConstants.CHUNK_WIDTH_BLOCKS) {
                chunks.add(new ChunkPos(SectionPos.blockToSectionCoord(face.blockX(x)),
                        SectionPos.blockToSectionCoord(face.blockZ(z))));
            }
        }

        return chunks;
    }

    private static CuboidFace.@Nullable Side sideOf(CuboidAtlas atlas, ChunkPos chunk) {
        CuboidFace face = atlas.faceAt(chunk.getMinBlockX(), chunk.getMinBlockZ());
        return face == null ? null : face.side();
    }
}
