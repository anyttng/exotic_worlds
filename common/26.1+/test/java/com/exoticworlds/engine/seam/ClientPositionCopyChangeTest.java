package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;

class ClientPositionCopyChangeTest {
    private static final int MIN_CHUNK = -16;
    private static final int MAX_CHUNK = 17;
    private static final WorldFold TORUS =
            WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(MIN_CHUNK, MAX_CHUNK, MIN_CHUNK, MAX_CHUNK)));
    private static final WorldFold CYLINDER_X = WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.UNBOUNDED.with(
            Direction.Axis.X, new WorldLoopBounds.AxisBounds.Looped(MIN_CHUNK, MAX_CHUNK))));
    private static final int LATTICE_WIDTH_CHUNKS = 32;
    private static final int SKEW_CHUNKS = 16;
    private static final WorldFold SKEWED =
            WorldFolds.of(FlatShape.latticeTorus(WorldLoopBounds.ofWidth(LATTICE_WIDTH_CHUNKS), SKEW_CHUNKS));
    private static final CuboidAtlas CUBE = new CuboidShape(20, 20, 20).atlas();
    private static final CuboidFace FRONT = CuboidFixtures.face(CUBE, CuboidFace.Side.FRONT);
    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(CUBE);

    private static final int VIEW_RADIUS_CHUNKS = 14;
    private static final int NEAR_SEAM_CHUNK = 14;
    private static final int STEP_CHUNKS = 5;
    private static final int LAST_FLIPPED_CHUNK = 2;
    private static final int CUBOID_VIEW_RADIUS_CHUNKS = 7;
    private static final int ACROSS_THE_VERTEX_CHUNKS = 2;
    private static final int ALONG_THE_VERTEX_CHUNKS = 1;

    @Test
    void aTeleportInsideOneLapChangesNoCopy() {
        ChunkTrackingView view = ChunkTrackingView.of(new ChunkPos(0, 0), VIEW_RADIUS_CHUNKS);
        ChunkPos to = new ChunkPos(1, 1);

        assertEquals(List.of(), new ClientPosition().chunksChangingSeats(TORUS, new ChunkPos(0, 0), to, view));
        assertEquals(List.of(), new ClientPosition().chunksChangingSeats(CYLINDER_X, new ChunkPos(0, 0), to, view));
        assertEquals(List.of(), new ClientPosition().chunksChangingSeats(SKEWED, new ChunkPos(0, 0), to, view));
    }

    @Test
    void aTeleportAcrossTheSeamChangesTheCopiesPastTheNewHalfWorld() {
        ChunkPos from = new ChunkPos(NEAR_SEAM_CHUNK, 0);
        ChunkPos to = new ChunkPos(NEAR_SEAM_CHUNK + STEP_CHUNKS, 0);
        ChunkTrackingView view = ChunkTrackingView.of(from, VIEW_RADIUS_CHUNKS);
        Set<ChunkPos> expected = viewChunks(view, pos -> pos.x() <= LAST_FLIPPED_CHUNK);

        assertEquals(expected, new HashSet<>(new ClientPosition().chunksChangingSeats(TORUS, from, to, view)));
        assertEquals(expected, new HashSet<>(new ClientPosition().chunksChangingSeats(CYLINDER_X, from, to, view)));
    }

    @Test
    void theCylinderChangesNoCopyAlongItsOpenAxis() {
        ChunkPos from = new ChunkPos(0, NEAR_SEAM_CHUNK);
        ChunkPos to = new ChunkPos(0, NEAR_SEAM_CHUNK + STEP_CHUNKS);
        ChunkTrackingView view = ChunkTrackingView.of(from, VIEW_RADIUS_CHUNKS);

        assertEquals(List.of(), new ClientPosition().chunksChangingSeats(CYLINDER_X, from, to, view));
        assertEquals(viewChunks(view, pos -> pos.z() <= LAST_FLIPPED_CHUNK),
                new HashSet<>(new ClientPosition().chunksChangingSeats(TORUS, from, to, view)));
    }

    @Test
    void aWholeLatticeLapChangesEveryCopyInView() {
        ChunkPos from = new ChunkPos(0, 0);
        ChunkPos to = new ChunkPos(SKEW_CHUNKS, LATTICE_WIDTH_CHUNKS);
        ChunkTrackingView view = ChunkTrackingView.of(from, VIEW_RADIUS_CHUNKS);

        assertEquals(viewChunks(view, pos -> true),
                new HashSet<>(new ClientPosition().chunksChangingSeats(SKEWED, from, to, view)));
    }

    @Test
    void aOneChunkStepBesideACuboidVertexChangesTheChunksWhoseSeatsChanged() {
        ChunkPos from = besideTheVertex();
        ChunkPos to = new ChunkPos(from.x(), from.z() - 1);
        ChunkTrackingView view = ChunkTrackingView.of(to, CUBOID_VIEW_RADIUS_CHUNKS);
        Set<ChunkPos> expected = viewChunks(view, pos -> !seatsOf(from, CUBOID.fold(pos))
                .equals(seatsOf(to, CUBOID.fold(pos))));

        assertEquals(expected, new HashSet<>(new ClientPosition().chunksChangingSeats(CUBOID, from, to, view)));
    }

    @Test
    void aOneChunkStepBesideACuboidVertexAlsoChangesAChunkThatGainsOrLosesASecondSeat() {
        ChunkPos from = besideTheVertex();
        ChunkPos to = new ChunkPos(from.x(), from.z() - 1);
        ChunkTrackingView view = ChunkTrackingView.of(to, CUBOID_VIEW_RADIUS_CHUNKS);
        Set<ChunkPos> sameNearestCopy = viewChunks(view, pos -> CUBOID.nearestCopy(from, CUBOID.fold(pos))
                .equals(CUBOID.nearestCopy(to, CUBOID.fold(pos)))
                && !seatsOf(from, CUBOID.fold(pos)).equals(seatsOf(to, CUBOID.fold(pos))));

        assertTrue(new ClientPosition().chunksChangingSeats(CUBOID, from, to, view).containsAll(sameNearestCopy));
    }

    private static ChunkPos besideTheVertex() {
        int vertexChunkX = SectionPos.blockToSectionCoord(FRONT.minBlockX());
        int vertexChunkZ = SectionPos.blockToSectionCoord(FRONT.minBlockZ());
        return new ChunkPos(vertexChunkX + ACROSS_THE_VERTEX_CHUNKS, vertexChunkZ + ALONG_THE_VERTEX_CHUNKS);
    }

    private static Set<ChunkPos> seatsOf(ChunkPos anchor, ChunkPos chunk) {
        Set<ChunkPos> seats = new HashSet<>();
        for (DeckTransformation move : CUBOID.nearestCopyTransformationsInView(anchor, chunk)) {
            seats.add(move.apply(chunk));
        }
        return seats;
    }

    @Test
    void aOneChunkStepOnATorusChangesNoCopyInView() {
        ChunkPos from = new ChunkPos(NEAR_SEAM_CHUNK, NEAR_SEAM_CHUNK);
        ChunkPos to = new ChunkPos(NEAR_SEAM_CHUNK + 1, NEAR_SEAM_CHUNK);
        ChunkTrackingView view = ChunkTrackingView.of(to, CUBOID_VIEW_RADIUS_CHUNKS);

        assertEquals(List.of(), new ClientPosition().chunksChangingSeats(TORUS, from, to, view));
    }

    private static Set<ChunkPos> viewChunks(ChunkTrackingView view, Predicate<ChunkPos> keep) {
        Set<ChunkPos> kept = new HashSet<>();
        view.forEach(pos -> {
            if (keep.test(pos)) {
                kept.add(pos);
            }
        });
        assertFalse(kept.isEmpty(), "the expected set holds no chunk in view, so the case grades nothing");
        return kept;
    }
}
