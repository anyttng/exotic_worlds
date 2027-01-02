package com.exoticworlds.engine.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

class VertexNeighborSeatsTest {
    private static final CuboidAtlas ATLAS = CuboidAtlas.of(24, 16, 20, 0, 0);
    private static final WorldFold FOLD = CuboidFixtures.cuboidFold(ATLAS);
    private static final Object LEVEL = new Object();
    private static final int VIEW_CHUNKS = 5;
    private static final int NEAR_VERTEX_CHUNKS = 3;

    private final HeldChunkSeats seats = new HeldChunkSeats();
    private final Map<Long, ChunkPos> held = new HashMap<>();
    private ChunkPos anchor;

    @ParameterizedTest
    @CsvSource({"26.4, 6.2", "6.2, 26.4", "24.5, 24.5", "40.5, 6.2"})
    void everyChunkAroundAVertexCanBeBuiltOnceTheViewArrived(double alongX, double alongZ) {
        ChunkPos vertex = enter(alongX, alongZ);

        int emptyNeighbors = 0;
        for (Map.Entry<Long, ChunkPos> entry : this.held.entrySet()) {
            ChunkPos seat = ChunkPositions.unpack(entry.getKey());
            if (!isWithin(seat, vertex, NEAR_VERTEX_CHUNKS) || !isWithin(seat, this.anchor, VIEW_CHUNKS - 1)) {
                continue;
            }

            for (int[] step : steps()) {
                if (!this.held.containsKey(moved(seat, step))) {
                    emptyNeighbors++;
                    assertFalse(this.seats.seatsOfNeighbor(LEVEL, FOLD, null, seat, step[0], step[1]).isEmpty(),
                            "the chunk at " + seat + " waits for a neighbor at step " + step[0] + ", " + step[1]);
                }
            }
        }

        assertTrue(emptyNeighbors > 0, "no chunk around the vertex had an empty neighbor, so nothing was tested");
    }

    @ParameterizedTest
    @CsvSource({"26.4, 6.2", "24.5, 24.5"})
    void aNeighborStillOnItsWayIsWaitedFor(double alongX, double alongZ) {
        ChunkPos vertex = enter(alongX, alongZ);
        ChunkPos late = this.held.get(ChunkPositions.pack(vertex));
        for (long seat : List.copyOf(this.held.keySet())) {
            if (this.held.get(seat).equals(late)) {
                this.seats.forget(LEVEL, seat);
            }
        }

        ChunkPos east = new ChunkPos(ChunkPositions.getX(vertex) + 1, ChunkPositions.getZ(vertex));
        assertTrue(this.seats.seatsOfNeighbor(LEVEL, FOLD, null, east, -1, 0).isEmpty(),
                "a neighbor the client holds nowhere counted as present");
    }

    private ChunkPos enter(double alongX, double alongZ) {
        CuboidFace front = ATLAS.faces().stream()
                .filter(face -> face.side().toString().equalsIgnoreCase("front")).findFirst().orElseThrow();
        Vec3 player = new Vec3(front.minBlockX() + alongX, 0.0, front.minBlockZ() + alongZ);
        assertEquals(VIEW_CHUNKS, FOLD.getMaxViewDistanceChunks(), "the view is not the one the game would send");
        this.anchor = new ChunkPos(
                SectionPos.blockToSectionCoord(player.x), SectionPos.blockToSectionCoord(player.z));
        for (int x = -VIEW_CHUNKS; x <= VIEW_CHUNKS; x++) {
            for (int z = -VIEW_CHUNKS; z <= VIEW_CHUNKS; z++) {
                ChunkPos seen = new ChunkPos(ChunkPositions.getX(this.anchor) + x,
                        ChunkPositions.getZ(this.anchor) + z);
                Vec3 center = new Vec3(seen.getMinBlockX() + 8.0, 0.0, seen.getMinBlockZ() + 8.0);
                ChunkPos canonical = groundSeen(player, seen, center);
                for (DeckTransformation move : FOLD.nearestCopyTransformationsInView(this.anchor, canonical)) {
                    long seat = ChunkPositions.pack(move.apply(canonical));
                    this.held.put(seat, canonical);
                    this.seats.record(LEVEL, seat, ChunkPositions.pack(canonical), move.getOrientation().inverse());
                }
            }
        }

        return new ChunkPos(SectionPos.blockToSectionCoord(front.minBlockX()),
                SectionPos.blockToSectionCoord(front.minBlockZ()));
    }

    private static ChunkPos groundSeen(Vec3 player, ChunkPos seen, Vec3 center) {
        DeckTransformation along = FOLD.foldTransformationAlong(player, center);
        return FOLD.fold((along == null ? FOLD.foldTransformation(center) : along).apply(seen));
    }

    private static boolean isWithin(ChunkPos seat, ChunkPos center, int reachChunks) {
        return Math.abs(ChunkPositions.getX(seat) - ChunkPositions.getX(center)) <= reachChunks
                && Math.abs(ChunkPositions.getZ(seat) - ChunkPositions.getZ(center)) <= reachChunks;
    }

    private static List<int[]> steps() {
        List<int[]> steps = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x != 0 || z != 0) {
                    steps.add(new int[] {x, z});
                }
            }
        }

        return steps;
    }

    private static long moved(ChunkPos seat, int[] step) {
        return ChunkPositions.pack(ChunkPositions.getX(seat) + step[0], ChunkPositions.getZ(seat) + step[1]);
    }
}
