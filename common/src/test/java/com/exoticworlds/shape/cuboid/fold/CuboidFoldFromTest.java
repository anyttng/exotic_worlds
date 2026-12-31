package com.exoticworlds.shape.cuboid.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.CompatFoldFixture;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

class CuboidFoldFromTest {
    private static final int GENERATION_RADIUS_CHUNKS = 11;
    private static final int NEIGHBOR_STEP_CHUNKS = 1;
    private static final int SOURCE_RADIUS_CHUNKS = 8;
    private static final int TORUS_REACH_CHUNKS = 40;
    private static final int TORUS_STEP_CHUNKS = 7;
    private static final int SECTION_Y = -3;
    private static final int REF_SECTION_Y = 5;
    private static final int BLOCK_Y = 64;
    private static final int TORUS_REACH_BLOCKS = 640;
    private static final int TORUS_STEP_BLOCKS = 97;
    private static final WorldFold CUBE_32 = CuboidFixtures.cuboidFold(new CuboidShape(32, 32, 32).atlas());
    private static final List<CuboidFold> PLAYABLE = List.of(
            CuboidFixtures.cuboidFold(new CuboidShape(16, 16, 16).atlas()),
            CuboidFixtures.cuboidFold(new CuboidShape(16, 24, 40).atlas()));

    private static long key(int chunkX, int chunkZ) {
        return ChunkPositions.pack(chunkX, chunkZ);
    }

    private static boolean isOnNet(WorldFold fold, long chunkKey) {
        return !fold.isOver(ChunkPositions.unpack(chunkKey));
    }

    private static List<Long> netChunksBesideAnEdge(CuboidFold fold) {
        List<Long> chunks = new ArrayList<>();
        for (CuboidFace face : fold.getAtlas().faces()) {
            int minChunkX = SectionPos.blockToSectionCoord(face.minBlockX());
            int minChunkZ = SectionPos.blockToSectionCoord(face.minBlockZ());
            int widthChunks = SectionPos.blockToSectionCoord(face.widthBlocks());
            int depthChunks = SectionPos.blockToSectionCoord(face.depthBlocks());
            for (int x = 0; x < widthChunks; x++) {
                for (int z = 0; z < depthChunks; z++) {
                    int fromEdge = Math.min(Math.min(x, widthChunks - 1 - x), Math.min(z, depthChunks - 1 - z));
                    if (fromEdge < GENERATION_RADIUS_CHUNKS) {
                        chunks.add(key(minChunkX + x, minChunkZ + z));
                    }
                }
            }
        }

        return chunks;
    }

    private static List<Long> neighborsOf(WorldFold fold, long chunkKey) {
        List<Long> neighbors = new ArrayList<>();
        int x = ChunkPos.getX(chunkKey);
        int z = ChunkPos.getZ(chunkKey);
        for (int offsetX = -NEIGHBOR_STEP_CHUNKS; offsetX <= NEIGHBOR_STEP_CHUNKS; offsetX++) {
            for (int offsetZ = -NEIGHBOR_STEP_CHUNKS; offsetZ <= NEIGHBOR_STEP_CHUNKS; offsetZ++) {
                if (offsetX != 0 || offsetZ != 0) {
                    neighbors.add(fold.foldChunkKeyFrom(chunkKey, key(x + offsetX, z + offsetZ)));
                }
            }
        }

        return neighbors;
    }

    private static Long2IntOpenHashMap graphDistances(WorldFold fold, long source,
            Long2ObjectOpenHashMap<List<Long>> neighbors) {
        Long2IntOpenHashMap distances = new Long2IntOpenHashMap();
        distances.defaultReturnValue(Integer.MAX_VALUE);
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        distances.put(source, 0);
        queue.enqueue(source);
        while (!queue.isEmpty()) {
            long chunk = queue.dequeueLong();
            int distance = distances.get(chunk);
            if (distance == GENERATION_RADIUS_CHUNKS) {
                continue;
            }

            List<Long> adjacent = neighbors.get(chunk);
            if (adjacent == null) {
                adjacent = neighborsOf(fold, chunk);
                neighbors.put(chunk, adjacent);
            }

            for (long neighbor : adjacent) {
                if (distances.putIfAbsent(neighbor, distance + 1) == Integer.MAX_VALUE) {
                    queue.enqueue(neighbor);
                }
            }
        }

        return distances;
    }

    @Test
    void aSlotOnTheDiagonalOfAnEmptyCornerTakesTheEdgeItsLineCrosses() {
        assertEquals(key(-7, -26), CUBE_32.foldChunkKeyFrom(key(-33, -16), key(-26, -26)));
    }

    @Test
    void aSlotPastAVertexFollowsItsLineOverTwoEdges() {
        assertEquals(key(69, -7), CUBE_32.foldChunkKeyFrom(key(-47, -16), key(-58, -27)));
    }

    @Test
    void aChunkOnTheNetComesBackAsGiven() {
        assertEquals(key(-20, -16), CUBE_32.foldChunkKeyFrom(key(-33, -16), key(-20, -16)));
    }

    @Test
    void everySlotOfAGenerationSquareLandsOnAFaceTheGraphReachesInTime() {
        for (CuboidFold fold : PLAYABLE) {
            Long2ObjectOpenHashMap<List<Long>> neighbors = new Long2ObjectOpenHashMap<>();
            for (long center : netChunksBesideAnEdge(fold)) {
                assertGenerationSquare(fold, center, graphDistances(fold, center, neighbors));
            }
        }
    }

    private static void assertGenerationSquare(WorldFold fold, long center, Long2IntOpenHashMap distances) {
        int centerX = ChunkPos.getX(center);
        int centerZ = ChunkPos.getZ(center);
        for (int x = centerX - GENERATION_RADIUS_CHUNKS; x <= centerX + GENERATION_RADIUS_CHUNKS; x++) {
            for (int z = centerZ - GENERATION_RADIUS_CHUNKS; z <= centerZ + GENERATION_RADIUS_CHUNKS; z++) {
                long requested = key(x, z);
                long slot = fold.foldChunkKeyFrom(center, requested);
                int ringChunks = Math.max(Math.abs(x - centerX), Math.abs(z - centerZ));
                Supplier<String> where = () -> "slot " + ChunkPos.getX(requested) + "," + ChunkPos.getZ(requested)
                        + " of " + ChunkPositions.unpack(center);
                assertTrue(isOnNet(fold, slot), where);
                assertTrue(distances.get(slot) <= ringChunks, where);
            }
        }
    }

    @Test
    void everyNeighborOfANetChunkIsOnTheNetAndSeesItBack() {
        for (CuboidFold fold : PLAYABLE) {
            for (long chunk : netChunksBesideAnEdge(fold)) {
                for (long neighbor : neighborsOf(fold, chunk)) {
                    String where = ChunkPositions.unpack(neighbor) + " beside " + ChunkPositions.unpack(chunk);

                    assertTrue(isOnNet(fold, neighbor), where);
                    assertTrue(neighborsOf(fold, neighbor).contains(chunk), where);
                }
            }
        }
    }

    @Test
    void theNeighborAcrossTheDiagonalOfAnEmptyCornerIsTheChunkPastTheVertex() {
        assertTrue(isOnNet(CUBE_32, CUBE_32.foldChunkKey(key(-17, -17))));
        assertEquals(key(-16, -17), CUBE_32.foldChunkKeyFrom(key(-17, -16), key(-17, -17)));
        assertEquals(key(-17, -16), CUBE_32.foldChunkKeyFrom(key(-16, -17), key(-17, -17)));
    }

    @Test
    void theChunkPastTheVertexFoldsAlikeAsAChunkPosAndAsASection() {
        assertEquals(new ChunkPos(-16, -17), CUBE_32.foldFrom(new ChunkPos(-17, -16), new ChunkPos(-17, -17)));
        assertEquals(SectionPos.asLong(-16, SECTION_Y, -17),
                CUBE_32.foldSectionNodeFrom(SectionPos.asLong(-17, REF_SECTION_Y, -16),
                        SectionPos.asLong(-17, SECTION_Y, -17)));
    }

    @Test
    void everyNeighborFoldsAsAChunkPosAndAsASectionWhereItsKeyFolds() {
        for (CuboidFold fold : PLAYABLE) {
            for (long chunk : netChunksBesideAnEdge(fold)) {
                ChunkPos center = ChunkPositions.unpack(chunk);
                long centerSection = SectionPos.asLong(ChunkPositions.getX(center), REF_SECTION_Y,
                        ChunkPositions.getZ(center));
                for (int offsetX = -NEIGHBOR_STEP_CHUNKS; offsetX <= NEIGHBOR_STEP_CHUNKS; offsetX++) {
                    for (int offsetZ = -NEIGHBOR_STEP_CHUNKS; offsetZ <= NEIGHBOR_STEP_CHUNKS; offsetZ++) {
                        ChunkPos neighbor = new ChunkPos(ChunkPositions.getX(center) + offsetX,
                                ChunkPositions.getZ(center) + offsetZ);
                        long folded = fold.foldChunkKeyFrom(chunk, ChunkPositions.pack(neighbor));
                        long section = fold.foldSectionNodeFrom(centerSection,
                                SectionPos.asLong(ChunkPositions.getX(neighbor), SECTION_Y,
                                        ChunkPositions.getZ(neighbor)));
                        String where = neighbor + " beside " + center;

                        assertEquals(ChunkPositions.unpack(folded), fold.foldFrom(center, neighbor), where);
                        assertEquals(SectionPos.asLong(ChunkPos.getX(folded), SECTION_Y, ChunkPos.getZ(folded)),
                                section, where);
                    }
                }
            }
        }
    }

    @Test
    void everyChunkOfASquareIsCarriedOntoTheChunkItFoldsTo() {
        for (CuboidFold fold : PLAYABLE) {
            for (long chunk : netChunksBesideAnEdge(fold)) {
                ChunkPos center = ChunkPositions.unpack(chunk);
                for (int x = ChunkPositions.getX(center) - SOURCE_RADIUS_CHUNKS; x <= ChunkPositions.getX(center)
                        + SOURCE_RADIUS_CHUNKS; x++) {
                    for (int z = ChunkPositions.getZ(center) - SOURCE_RADIUS_CHUNKS; z <= ChunkPositions.getZ(center)
                            + SOURCE_RADIUS_CHUNKS; z++) {
                        ChunkPos raw = new ChunkPos(x, z);

                        assertEquals(fold.foldFrom(center, raw), fold.deckTransformationFrom(center, raw).apply(raw),
                                () -> raw + " of " + center);
                    }
                }
            }
        }
    }

    @Test
    void theChunkPastTheVertexIsCarriedOverTheEdgeItsLineCrosses() {
        ChunkPos diagonal = new ChunkPos(-17, -17);

        assertEquals(new ChunkPos(-16, -17),
                CUBE_32.deckTransformationFrom(new ChunkPos(-17, -16), diagonal).apply(diagonal));
        assertEquals(new ChunkPos(-17, -16),
                CUBE_32.deckTransformationFrom(new ChunkPos(-16, -17), diagonal).apply(diagonal));
    }

    @Test
    void aBlockOnTheDiagonalOfAnEmptyCornerTakesTheEdgeItsLineCrosses() {
        BlockPos diagonal = new BlockPos(-262, BLOCK_Y, -262);
        ChunkPos diagonalChunk = new ChunkPos(-17, -17);
        Vec3 onWest = new Vec3(-264.0, BLOCK_Y, -248.0);
        Vec3 onNorth = new Vec3(-248.0, BLOCK_Y, -264.0);

        assertFalse(CUBE_32.isOver(CUBE_32.fold(diagonal)));
        assertEquals(CUBE_32.deckTransformationFrom(new ChunkPos(-17, -16), diagonalChunk).apply(diagonal),
                CUBE_32.foldFrom(onWest, diagonal));
        assertEquals(CUBE_32.deckTransformationFrom(new ChunkPos(-16, -17), diagonalChunk).apply(diagonal),
                CUBE_32.foldFrom(onNorth, diagonal));
        assertFalse(CUBE_32.isOver(CUBE_32.foldFrom(onWest, diagonal)));
        assertFalse(CUBE_32.isOver(CUBE_32.foldFrom(onNorth, diagonal)));
    }

    @Test
    void aBlockOnTheNetComesBackAsGiven() {
        BlockPos onNet = new BlockPos(-250, BLOCK_Y, -262);

        assertSame(onNet, CUBE_32.foldFrom(new Vec3(-264.0, BLOCK_Y, -248.0), onNet));
    }

    @Test
    void aBlockFromAPointOffTheNetFoldsAlone() {
        BlockPos diagonal = new BlockPos(-262, BLOCK_Y, -262);

        assertEquals(CUBE_32.fold(diagonal), CUBE_32.foldFrom(new Vec3(-270.0, BLOCK_Y, -270.0), diagonal));
    }

    @Test
    void aTorusFoldsABlockFromAnyPointAsItFoldsAlone() {
        Vec3 ref = new Vec3(0.5, BLOCK_Y, 0.5);
        for (WorldFold fold : List.of(CompatFoldFixture.PER_AXIS, CompatFoldFixture.DECK_TORUS)) {
            for (int x = -TORUS_REACH_BLOCKS; x <= TORUS_REACH_BLOCKS; x += TORUS_STEP_BLOCKS) {
                for (int z = -TORUS_REACH_BLOCKS; z <= TORUS_REACH_BLOCKS; z += TORUS_STEP_BLOCKS) {
                    BlockPos pos = new BlockPos(x, BLOCK_Y, z);

                    assertEquals(fold.fold(pos), fold.foldFrom(ref, pos), pos.toString());
                }
            }
        }
    }

    @Test
    void aTorusFoldsFromAnyChunkAsItFoldsAlone() {
        for (WorldFold torus : List.of(CompatFoldFixture.PER_AXIS, CompatFoldFixture.DECK_TORUS)) {
            PeriodicFold fold = PeriodicFold.of(torus);
            long ref = key(0, 0);
            ChunkPos refPos = ChunkPositions.unpack(ref);
            long refSection = SectionPos.asLong(0, REF_SECTION_Y, 0);
            for (int x = -TORUS_REACH_CHUNKS; x <= TORUS_REACH_CHUNKS; x += TORUS_STEP_CHUNKS) {
                for (int z = -TORUS_REACH_CHUNKS; z <= TORUS_REACH_CHUNKS; z += TORUS_STEP_CHUNKS) {
                    long section = SectionPos.asLong(x, SECTION_Y, z);

                    assertEquals(fold.foldChunkKey(key(x, z)), fold.foldChunkKeyFrom(ref, key(x, z)));
                    assertEquals(fold.fold(new ChunkPos(x, z)), fold.foldFrom(refPos, new ChunkPos(x, z)));
                    assertEquals(fold.foldSectionNode(section), fold.foldSectionNodeFrom(refSection, section));
                    assertEquals(fold.deckTransformation(new ChunkPos(x, z), fold.fold(new ChunkPos(x, z))),
                            fold.deckTransformationFrom(refPos, new ChunkPos(x, z)));
                }
            }
        }
    }
}
