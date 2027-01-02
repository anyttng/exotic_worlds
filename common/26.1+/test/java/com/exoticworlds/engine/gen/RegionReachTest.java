package com.exoticworlds.engine.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.fold.ChunkSeat;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

class RegionReachTest {
    private static final PeriodicFold TORUS =
            PeriodicFold.of(WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(64))));
    private static final ChunkPos CENTER = new ChunkPos(31, 0);
    private static final int TORUS_LAP_CHUNKS = 64;
    private static final int REACH_CHUNKS = 2;
    private static final int FEATURES_REACH_CHUNKS = 9;

    private static final WorldFold CUBE_32 = CuboidFixtures.cuboidFold(new CuboidShape(32, 32, 32).atlas());
    private static final List<ChunkPos> CENTERS_BESIDE_A_VERTEX = List.of(new ChunkPos(-17, -16), new ChunkPos(-16, -17));
    private static final ChunkPos PAST_THE_VERTEX = new ChunkPos(-17, -17);
    private static final int VERTEX_CHUNK = -16;
    private static final int REGION_RADIUS_CHUNKS = 8;
    private static final int BLOCK_Y = 64;
    private static final int LAST_LOCAL_BLOCK = 15;
    private static final int MIDDLE_LOCAL_BLOCK = 7;

    private record Placement(ChunkPos center, DeckTransformation move, ChunkPos moved) {
    }

    private static ChunkPos answeredChunk(WorldFold fold, RegionReach reach, int chunkX, int chunkZ) {
        ChunkPos named = reach.restatedName(chunkX, chunkZ);
        return fold.foldFrom(reach.center(), named == null ? new ChunkPos(chunkX, chunkZ) : named);
    }

    private static List<BlockPos> blocksOf(ChunkPos chunk) {
        int minX = chunk.getMinBlockX();
        int minZ = chunk.getMinBlockZ();
        return List.of(
                new BlockPos(minX, BLOCK_Y, minZ),
                new BlockPos(minX + LAST_LOCAL_BLOCK, BLOCK_Y, minZ),
                new BlockPos(minX, BLOCK_Y, minZ + LAST_LOCAL_BLOCK),
                new BlockPos(minX + LAST_LOCAL_BLOCK, BLOCK_Y, minZ + LAST_LOCAL_BLOCK),
                new BlockPos(minX + MIDDLE_LOCAL_BLOCK, BLOCK_Y, minZ + MIDDLE_LOCAL_BLOCK));
    }

    private static @Nullable Placement placementOf(ChunkPos center, ChunkPos referenceChunk) {
        DeckTransformation move = CUBE_32.nearestCopyTransformation(referenceChunk.getMiddleBlockPosition(BLOCK_Y),
                center.getMiddleBlockPosition(BLOCK_Y));
        ChunkPos moved = ChunkPos.containing(move.apply(center.getWorldPosition()));
        return moved.equals(center) || center.getChessboardDistance(moved) >= FEATURES_REACH_CHUNKS
                ? null
                : new Placement(center, move, moved);
    }

    private static List<Placement> placementsOntoACopyInsideTheReach() {
        List<Placement> placements = new ArrayList<>();
        for (ChunkPos center : CENTERS_BESIDE_A_VERTEX) {
            for (int x = VERTEX_CHUNK - REGION_RADIUS_CHUNKS; x <= VERTEX_CHUNK + REGION_RADIUS_CHUNKS; x++) {
                for (int z = VERTEX_CHUNK - REGION_RADIUS_CHUNKS; z <= VERTEX_CHUNK + REGION_RADIUS_CHUNKS; z++) {
                    Placement placement = placementOf(center, new ChunkPos(x, z));
                    if (placement != null) {
                        placements.add(placement);
                    }
                }
            }
        }

        return placements;
    }

    private static RegionReach framedRegionOf(Placement placement) {
        return RegionReach.of(CUBE_32, placement.center(), FEATURES_REACH_CHUNKS).framedBy(placement.move().inverse());
    }

    @Test
    void aChunkInsideTheStepsReachKeepsItsOwnCoordinates() {
        assertNull(RegionReach.of(TORUS, CENTER, REACH_CHUNKS).restatedName(32, 0));
    }

    @Test
    void aChunkPastTheReachWithoutANearerCopyKeepsItsOwnCoordinates() {
        assertNull(RegionReach.of(TORUS, CENTER, REACH_CHUNKS).restatedName(28, 0));
    }

    @Test
    void aChunkPastTheReachTakesItsCopyNearestTheGeneratingChunk() {
        assertEquals(new ChunkPos(33, 0), RegionReach.of(TORUS, CENTER, REACH_CHUNKS).restatedName(-31, 0));
    }

    @Test
    void anUnwrappedLevelNeverMovesAChunk() {
        RegionReach unwrapped = RegionReach.of(null, CENTER, REACH_CHUNKS);

        assertNull(unwrapped.restatedName(-31, 0));
        assertSame(DeckTransformation.IDENTITY, unwrapped.restatingMove(-31, 0));
        assertSame(DeckTransformation.IDENTITY, unwrapped.moveToAnsweredChunk(-31, 0));
    }

    @Test
    void everySlotOfARegionBesideAVertexIsCarriedOntoTheChunkTheRegionAnswers() {
        for (ChunkPos center : CENTERS_BESIDE_A_VERTEX) {
            RegionReach reach = RegionReach.of(CUBE_32, center, REACH_CHUNKS);
            for (int x = center.x() - REGION_RADIUS_CHUNKS; x <= center.x() + REGION_RADIUS_CHUNKS; x++) {
                for (int z = center.z() - REGION_RADIUS_CHUNKS; z <= center.z() + REGION_RADIUS_CHUNKS; z++) {
                    ChunkPos answered = answeredChunk(CUBE_32, reach, x, z);
                    DeckTransformation move = reach.moveToAnsweredChunk(x, z);
                    String where = "slot " + x + "," + z + " of " + center;

                    assertEquals(answered, move.apply(new ChunkPos(x, z)), where);
                    for (BlockPos block : blocksOf(new ChunkPos(x, z))) {
                        BlockPos seated = move.apply(block);

                        assertTrue(ChunkSeat.isSittingIn(answered, seated.getX(), seated.getZ()),
                                block + " of " + where + " sat at " + seated);
                    }
                }
            }
        }
    }

    @Test
    void theSlotPastTheVertexIsCarriedWhereTheAbsoluteFoldMisses() {
        ChunkPos center = CENTERS_BESIDE_A_VERTEX.getLast();
        DeckTransformation move = RegionReach.of(CUBE_32, center, REACH_CHUNKS)
                .moveToAnsweredChunk(PAST_THE_VERTEX.x(), PAST_THE_VERTEX.z());

        assertEquals(new ChunkPos(-17, -16), move.apply(PAST_THE_VERTEX));
        assertNotEquals(move.apply(PAST_THE_VERTEX), CUBE_32.fold(PAST_THE_VERTEX));
    }

    @Test
    void aTorusSlotIsCarriedByTheDeckTransformationOntoTheChunkItHolds() {
        RegionReach reach = RegionReach.of(TORUS, CENTER, REACH_CHUNKS);
        for (int x = CENTER.x() - REGION_RADIUS_CHUNKS; x <= CENTER.x() + REGION_RADIUS_CHUNKS; x++) {
            for (int z = CENTER.z() - REGION_RADIUS_CHUNKS; z <= CENTER.z() + REGION_RADIUS_CHUNKS; z++) {
                ChunkPos answered = answeredChunk(TORUS, reach, x, z);
                DeckTransformation move = reach.moveToAnsweredChunk(x, z);
                for (BlockPos block : blocksOf(new ChunkPos(x, z))) {
                    assertEquals(TORUS.deckTransformation(ChunkPos.containing(block), answered).apply(block),
                            move.apply(block), block + " of slot " + x + "," + z);
                }
            }
        }
    }

    @Test
    void besideAVertexAPlacementCanSeatTheChunkOnACopyTheRegionReadsAsAnotherChunk() {
        List<Placement> placements = placementsOntoACopyInsideTheReach();

        assertFalse(placements.isEmpty());
        assertTrue(placements.stream().anyMatch(placement -> {
            ChunkPos moved = placement.moved();
            RegionReach unframed = RegionReach.of(CUBE_32, placement.center(), FEATURES_REACH_CHUNKS);
            return !unframed.moveToAnsweredChunk(moved.x(), moved.z()).apply(moved).equals(placement.center());
        }));
    }

    @Test
    void aFramedPlacementReadsItsMovedChunkAsTheGeneratingChunk() {
        for (Placement placement : placementsOntoACopyInsideTheReach()) {
            ChunkPos moved = placement.moved();
            DeckTransformation move = framedRegionOf(placement).moveToAnsweredChunk(moved.x(), moved.z());
            for (BlockPos block : blocksOf(moved)) {
                BlockPos seated = move.apply(block);

                assertTrue(ChunkSeat.isSittingIn(placement.center(), seated.getX(), seated.getZ()),
                        block + " of " + moved + " placed into " + placement.center() + " sat at " + seated);
            }
        }
    }

    @Test
    void everySlotAroundAFramedPlacementAnswersTheChunkTheRegionHoldsUnderItsFramedName() {
        for (Placement placement : placementsOntoACopyInsideTheReach()) {
            RegionReach framed = framedRegionOf(placement);
            RegionReach unframed = RegionReach.of(CUBE_32, placement.center(), FEATURES_REACH_CHUNKS);
            DeckTransformation frame = placement.move().inverse();
            ChunkPos moved = placement.moved();
            for (int x = moved.x() - FEATURES_REACH_CHUNKS; x <= moved.x() + FEATURES_REACH_CHUNKS; x++) {
                for (int z = moved.z() - FEATURES_REACH_CHUNKS; z <= moved.z() + FEATURES_REACH_CHUNKS; z++) {
                    ChunkPos framedName = frame.apply(new ChunkPos(x, z));
                    ChunkPos answered = answeredChunk(CUBE_32, unframed, framedName.x(), framedName.z());
                    String where = "slot " + x + "," + z + " placed into " + placement.center();

                    assertEquals(answered, answeredChunk(CUBE_32, framed, x, z), where);
                    assertEquals(answered, framed.moveToAnsweredChunk(x, z).apply(new ChunkPos(x, z)), where);
                }
            }
        }
    }

    @Test
    void aPlacementALapAwayAnswersWhatThePastTheReachCopyAnswered() {
        ChunkPos moved = new ChunkPos(CENTER.x() - TORUS_LAP_CHUNKS, CENTER.z());
        RegionReach unframed = RegionReach.of(TORUS, CENTER, FEATURES_REACH_CHUNKS);
        RegionReach framed = unframed.framedBy(TORUS.deckTransformation(CENTER, moved).inverse());
        for (int x = moved.x() - REGION_RADIUS_CHUNKS; x <= moved.x() + REGION_RADIUS_CHUNKS; x++) {
            for (int z = moved.z() - REGION_RADIUS_CHUNKS; z <= moved.z() + REGION_RADIUS_CHUNKS; z++) {
                DeckTransformation framedMove = framed.moveToAnsweredChunk(x, z);
                DeckTransformation unframedMove = unframed.moveToAnsweredChunk(x, z);
                for (BlockPos block : blocksOf(new ChunkPos(x, z))) {
                    assertEquals(unframedMove.apply(block), framedMove.apply(block), block + " of slot " + x + "," + z);
                }
            }
        }
    }
}
