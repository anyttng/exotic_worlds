package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.fold.CornerLine;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.VertexLoopWalk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

class TranslationContextCornerSeatTest {
    private static final CornerLine LINE = CornerLine.besideTheFrontVertex(VertexLoopWalk.ATLAS);
    private static final int TORUS_WIDTH_CHUNKS = 32;
    private static final int TORUS_VIEW_DISTANCE_CHUNKS = 8;
    private static final WorldFold TORUS =
            WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(TORUS_WIDTH_CHUNKS)));
    private static final ChunkPos TORUS_CHUNK_IN_VIEW = new ChunkPos(5, 3);
    private static final double AT_THE_VERTEX_BLOCKS = 8.0;
    private static final double BEHIND_ACROSS_BLOCKS = 12.0;
    private static final double BEHIND_ALONG_BLOCKS = 24.0;
    private static final int SWEEP_CHUNKS = 7;

    @Test
    void aChunkTheLineCutsIsSeatedOnBothSidesOfTheCorner() {
        TranslationContext context = VertexLoopWalk.contextOf(playerBesideTheVertex());

        assertEquals(Set.of(LINE.cut(), LINE.turnedSeat()), seatsOf(context, LINE.cut()));
    }

    @Test
    void aChunkAwayFromTheLineIsSeatedOnce() {
        TranslationContext context = VertexLoopWalk.contextOf(playerBesideTheVertex());

        assertEquals(Set.of(LINE.control()), seatsOf(context, LINE.control()));
    }

    @Test
    void aChunkOnATorusIsSeatedOnce() {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(0.0, 0.0, Level.OVERWORLD, TORUS);
        TranslationContext context = new TranslationContext(TORUS, clientPosition,
                size -> {
                    throw new UnsupportedOperationException();
                },
                RegistryAccess.EMPTY,
                Level.OVERWORLD, TORUS_VIEW_DISTANCE_CHUNKS, TORUS_VIEW_DISTANCE_CHUNKS, entityId -> null,
                entityId -> null, () -> {
                }, false);

        assertEquals(Set.of(TORUS_CHUNK_IN_VIEW), seatsOf(context, TORUS_CHUNK_IN_VIEW));
    }

    @Test
    void aForgetOfAChunkTheLineCutsReachesBothSeats() {
        List<ChunkPos> candidates = VertexLoopWalk.contextOf(playerBesideTheVertex()).forgetCandidates(LINE.cut());

        assertTrue(candidates.containsAll(Set.of(LINE.cut(), LINE.turnedSeat())), candidates::toString);
    }

    @Test
    void aForgetFromTheChunkAtTheVertexReachesEverySeatTheDoorSent() {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(LINE.vertex().x + AT_THE_VERTEX_BLOCKS, LINE.vertex().z + AT_THE_VERTEX_BLOCKS,
                Level.OVERWORLD, VertexLoopWalk.FOLD);
        TranslationContext context = VertexLoopWalk.contextOf(clientPosition);
        ChunkPos behind = ChunkPos.containing(BlockPos.containing(
                LINE.vertex().x + BEHIND_ACROSS_BLOCKS, LINE.vertex().y, LINE.vertex().z - BEHIND_ALONG_BLOCKS));
        Set<ChunkPos> seats = seatsOf(context, behind);
        List<ChunkPos> candidates = context.forgetCandidates(behind);

        assertEquals(2, seats.size(), seats::toString);
        assertTrue(candidates.containsAll(seats), () -> "seats " + seats + ", forget candidates " + candidates);
    }

    @Test
    void aForgetWhileTheHeldCenterLagsTheAnchorReachesEverySeatTheDoorSent() {
        ClientPosition clientPosition = playerBesideTheVertex();
        clientPosition.setHeldCacheCenter(new ChunkPos(LINE.anchor().x() + 1, LINE.anchor().z() + 1));
        TranslationContext context = VertexLoopWalk.contextOf(clientPosition);
        List<String> misses = new ArrayList<>();
        for (int chunkX = LINE.anchor().x() - SWEEP_CHUNKS; chunkX <= LINE.anchor().x() + SWEEP_CHUNKS; chunkX++) {
            for (int chunkZ = LINE.anchor().z() - SWEEP_CHUNKS; chunkZ <= LINE.anchor().z() + SWEEP_CHUNKS; chunkZ++) {
                ChunkPos physical = VertexLoopWalk.FOLD.fold(new ChunkPos(chunkX, chunkZ));
                Set<ChunkPos> seats = seatsOf(context, physical);
                List<ChunkPos> candidates = context.forgetCandidates(physical);
                if (!candidates.containsAll(seats)) {
                    misses.add(physical + " seats " + seats + " candidates " + candidates);
                }
            }
        }

        assertEquals(List.of(), misses);
    }

    private static ClientPosition playerBesideTheVertex() {
        ClientPosition clientPosition = new ClientPosition();
        clientPosition.rebase(LINE.player().x, LINE.player().z, Level.OVERWORLD, VertexLoopWalk.FOLD);
        return clientPosition;
    }

    private static Set<ChunkPos> seatsOf(TranslationContext context, ChunkPos chunk) {
        Set<ChunkPos> seats = new HashSet<>();
        seats.add(context.toClient(chunk));
        int count = context.seatPass().getSeats();
        for (int seat = 1; seat < count; seat++) {
            context.seatPass().answer(seat);
            seats.add(context.toClient(chunk));
        }

        context.seatPass().reset();
        assertEquals(count, seats.size(), "every seat a pass answers is a seat of its own");
        return seats;
    }
}
