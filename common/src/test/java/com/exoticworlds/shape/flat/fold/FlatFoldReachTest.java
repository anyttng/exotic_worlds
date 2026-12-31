package com.exoticworlds.shape.flat.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;

class FlatFoldReachTest {
    private static final int X_WIDTH_CHUNKS = 64;
    private static final int Z_WIDTH_CHUNKS = 20;
    private static final int SKEW_CHUNKS = 5;
    private static final double FAR_SPAN = 1.0E9;

    private static WorldFold torus() {
        return WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidths(X_WIDTH_CHUNKS, Z_WIDTH_CHUNKS)));
    }

    private static WorldFold cylinder() {
        return WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, X_WIDTH_CHUNKS)));
    }

    private static WorldFold skewedTorus() {
        return WorldFolds.of(
                FlatShape.latticeTorus(WorldLoopBounds.ofWidths(X_WIDTH_CHUNKS, Z_WIDTH_CHUNKS), SKEW_CHUNKS));
    }

    @Test
    void aLoopedAxisFitsHalfItsWidth() {
        for (WorldFold fold : List.of(torus(), skewedTorus())) {
            assertTrue(fold.canFitInHalfChunks(Direction.Axis.X, 32));
            assertFalse(fold.canFitInHalfChunks(Direction.Axis.X, 33));
            assertTrue(fold.canFitInHalfChunks(Direction.Axis.Z, 10));
            assertFalse(fold.canFitInHalfChunks(Direction.Axis.Z, 11));
            assertTrue(fold.canFitInHalfBlocks(Direction.Axis.X, 512));
            assertFalse(fold.canFitInHalfBlocks(Direction.Axis.X, 512.5));
            assertTrue(fold.canFitInHalfBlocks(Direction.Axis.Z, 160));
            assertFalse(fold.canFitInHalfBlocks(Direction.Axis.Z, 160.5));
        }
    }

    @Test
    void anOpenAxisFitsAnySpan() {
        WorldFold fold = cylinder();

        assertTrue(fold.canFitInHalfChunks(Direction.Axis.X, 32));
        assertFalse(fold.canFitInHalfChunks(Direction.Axis.X, 33));
        assertTrue(fold.canFitInHalfChunks(Direction.Axis.Z, FAR_SPAN));
        assertTrue(fold.canFitInHalfBlocks(Direction.Axis.Z, FAR_SPAN));
    }

    @Test
    void aCopyWithinReachStandsAlone() {
        assertEquals(List.of(new ChunkPos(33, 0)),
                torus().copiesInReach(new ChunkPos(30, 0), new ChunkPos(-31, 0), 4));
    }

    @Test
    void aTorusAddsTheLapTowardTheRefOnEachAxisPastReach() {
        assertEquals(
                List.of(new ChunkPos(33, 11), new ChunkPos(33, -9), new ChunkPos(-31, 11), new ChunkPos(-31, -9)),
                torus().copiesInReach(new ChunkPos(30, 9), new ChunkPos(-31, -9), 1));
    }

    @Test
    void aCylinderAddsNoLapOnItsOpenAxis() {
        assertEquals(List.of(new ChunkPos(33, 40), new ChunkPos(-31, 40)),
                cylinder().copiesInReach(new ChunkPos(30, 0), new ChunkPos(-31, 40), 2));
    }

    @Test
    void aSkewedTorusShiftsTheZLapBySkew() {
        assertEquals(
                List.of(new ChunkPos(33, 11), new ChunkPos(28, -9), new ChunkPos(-31, 11), new ChunkPos(-36, -9)),
                skewedTorus().copiesInReach(new ChunkPos(30, 9), new ChunkPos(28, -9), 1));
    }
}
