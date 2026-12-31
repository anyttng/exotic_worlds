package com.exoticworlds.compat.distanthorizons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.seibel.distanthorizons.core.pos.DhChunkPos;

class DhChunkKeysTest {
    private static final int CHUNK_BLOCKS = 16;

    private final DhLattice tiny = torus(-16, 16);
    private final DhLattice offGrid = torus(-937, 938);

    private static DhLattice torus(int minChunk, int maxChunk) {
        AxisBounds.Looped looped = new AxisBounds.Looped(minChunk, maxChunk);
        return DhLattice.of(WorldFolds.of(ShapeFixtures.torus(new WorldLoopBounds(looped, looped))));
    }

    private static int periodChunks(DhLattice lattice) {
        return (int) (DhFold.period(lattice, DhKeys.LEAF).xBlocks() / CHUNK_BLOCKS);
    }

    @Test
    void returnsTheMapItselfWithoutAShape() {
        Map<DhChunkPos, Integer> hashes = Map.of(new DhChunkPos(5000, 0), 1);
        assertSame(hashes, DhKeys.foldChunkKeys(null, hashes));
    }

    @Test
    void returnsTheMapItselfWhenNoKeyMoves() {
        Map<DhChunkPos, Integer> hashes = Map.of(new DhChunkPos(0, 0), 1, new DhChunkPos(3, -2), 2);
        assertSame(hashes, DhKeys.foldChunkKeys(this.tiny, hashes));
        assertSame(hashes, DhKeys.foldChunkKeys(this.offGrid, hashes));
    }

    @Test
    void filesAKeyOnePeriodAwayUnderTheCanonicalKey() {
        for (DhLattice lattice : new DhLattice[] {this.tiny, this.offGrid}) {
            int period = periodChunks(lattice);
            Map<DhChunkPos, Integer> hashes = Map.of(new DhChunkPos(3 + period, -2 - period), 7);
            Map<DhChunkPos, Integer> folded = DhKeys.foldChunkKeys(lattice, hashes);
            assertEquals(Map.of(new DhChunkPos(3, -2), 7), folded);
        }
    }

    @Test
    void keepsOneKeyForTwoLapsOfOneChunk() {
        for (DhLattice lattice : new DhLattice[] {this.tiny, this.offGrid}) {
            int period = periodChunks(lattice);
            Map<DhChunkPos, Integer> hashes = new HashMap<>();
            hashes.put(new DhChunkPos(1, 1), 9);
            hashes.put(new DhChunkPos(1 + period, 1), 9);
            assertEquals(Map.of(new DhChunkPos(1, 1), 9), DhKeys.foldChunkKeys(lattice, hashes));
        }
    }
}
