package com.exoticworlds.engine.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.accessors.SeatedChunk;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.ShapeFixtures;

import net.minecraft.world.level.ChunkPos;

class HeldChunkSeatsTest {
    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-32, 32, -32, 32)));
    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(CuboidAtlas.of(16, 16, 16, 0, 0));
    private static final ChunkPos IN_THE_CORNER = new ChunkPos(15, 15);
    private static final ChunkPos WEST = new ChunkPos(15, 16);
    private static final ChunkPos FRONT = new ChunkPos(16, 17);
    private static final Object LEVEL = new Object();
    private static final Object NEXT_LEVEL = new Object();

    @Test
    void aRecordedSeatAnswersOverThePlainFold() {
        HeldChunkSeats seats = new HeldChunkSeats();
        seats.record(LEVEL, ChunkPositions.pack(IN_THE_CORNER), ChunkPositions.pack(FRONT), FoldOrientation.QUARTER_TURN_CLOCKWISE);

        assertEquals(new HeldChunkSeats.Seat(FRONT, FoldOrientation.QUARTER_TURN_CLOCKWISE),
                seats.seatOf(LEVEL, CUBOID, IN_THE_CORNER), "the record the server sent did not win over the plain fold");
    }

    @Test
    void aSecondSeatReplacesTheFirst() {
        HeldChunkSeats seats = new HeldChunkSeats();
        seats.record(LEVEL, ChunkPositions.pack(IN_THE_CORNER), ChunkPositions.pack(FRONT), FoldOrientation.QUARTER_TURN_CLOCKWISE);
        seats.record(LEVEL, ChunkPositions.pack(IN_THE_CORNER), ChunkPositions.pack(WEST), FoldOrientation.QUARTER_TURN_COUNTERCLOCKWISE);

        assertEquals(new HeldChunkSeats.Seat(WEST, FoldOrientation.QUARTER_TURN_COUNTERCLOCKWISE),
                seats.seatOf(LEVEL, CUBOID, IN_THE_CORNER), "a reseated chunk kept its old seat");
    }

    @Test
    void anUnloadedChunkFallsBackToThePlainFold() {
        HeldChunkSeats seats = new HeldChunkSeats();
        seats.record(LEVEL, ChunkPositions.pack(IN_THE_CORNER), ChunkPositions.pack(FRONT), FoldOrientation.QUARTER_TURN_CLOCKWISE);
        seats.forget(LEVEL, ChunkPositions.pack(IN_THE_CORNER));

        assertEquals(plain(CUBOID, IN_THE_CORNER), seats.seatOf(LEVEL, CUBOID, IN_THE_CORNER),
                "an unloaded chunk kept its seat");
    }

    @Test
    void anotherLevelSeesNoSeatAndDropsTheOldOnes() {
        HeldChunkSeats seats = new HeldChunkSeats();
        seats.record(LEVEL, ChunkPositions.pack(IN_THE_CORNER), ChunkPositions.pack(FRONT), FoldOrientation.QUARTER_TURN_CLOCKWISE);

        assertEquals(plain(CUBOID, IN_THE_CORNER), seats.seatOf(NEXT_LEVEL, CUBOID, IN_THE_CORNER),
                "a seat recorded on one level answered on another");
        seats.record(NEXT_LEVEL, ChunkPositions.pack(WEST), ChunkPositions.pack(WEST), FoldOrientation.IDENTITY);
        assertEquals(plain(CUBOID, IN_THE_CORNER), seats.seatOf(LEVEL, CUBOID, IN_THE_CORNER),
                "the old level's seats outlived the switch");
    }

    @Test
    void anUprightWorldAnswersThePlainFold() {
        HeldChunkSeats seats = new HeldChunkSeats();
        ChunkPos pastTheSeam = new ChunkPos(40, 5);

        assertEquals(new HeldChunkSeats.Seat(new ChunkPos(-24, 5), FoldOrientation.IDENTITY),
                seats.seatOf(LEVEL, TORUS, pastTheSeam), "a torus chunk one lap east did not fold back upright");
        assertEquals(new HeldChunkSeats.Seat(pastTheSeam, FoldOrientation.IDENTITY),
                seats.seatOf(LEVEL, null, pastTheSeam), "an unshaped world moved the chunk");
    }

    @Test
    void aChunkCarriesTheSeatItWasLoadedWithOverTheRecordForItsPosition() {
        HeldChunkSeats seats = new HeldChunkSeats();
        SeatedChunk loadedAsFront = new StampedChunk(FRONT, FoldOrientation.QUARTER_TURN_CLOCKWISE);
        seats.record(LEVEL, ChunkPositions.pack(IN_THE_CORNER), ChunkPositions.pack(WEST), FoldOrientation.HALF_TURN);

        assertEquals(new HeldChunkSeats.Seat(FRONT, FoldOrientation.QUARTER_TURN_CLOCKWISE),
                seats.seatOf(LEVEL, CUBOID, loadedAsFront, IN_THE_CORNER),
                "a chunk object loaded as Front took the newer record of its position");
        assertEquals(new HeldChunkSeats.Seat(WEST, FoldOrientation.HALF_TURN),
                seats.seatOf(LEVEL, CUBOID, new SeatedChunk() {
                }, IN_THE_CORNER), "a chunk with no seat of its own did not fall back to its position's record");
        assertEquals(new HeldChunkSeats.Seat(WEST, FoldOrientation.HALF_TURN),
                seats.seatOf(LEVEL, CUBOID, null, IN_THE_CORNER), "a collected chunk did not fall back to its position's record");
    }

    private record StampedChunk(ChunkPos canonical, FoldOrientation toCanonical) implements SeatedChunk {
        @Override
        public ChunkPos exotic_worlds$getCanonicalChunk() {
            return this.canonical;
        }

        @Override
        public FoldOrientation exotic_worlds$getToCanonical() {
            return this.toCanonical;
        }
    }

    private static HeldChunkSeats.Seat plain(WorldFold fold, ChunkPos chunk) {
        WorldFold.Folded<ChunkPos> folded = fold.foldOriented(chunk);
        return new HeldChunkSeats.Seat(folded.value(), folded.orientation());
    }
}
