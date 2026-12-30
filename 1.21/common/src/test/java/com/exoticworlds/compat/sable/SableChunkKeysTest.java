package com.exoticworlds.compat.sable;

import static com.exoticworlds.compat.CompatFoldFixture.PER_AXIS;
import static com.exoticworlds.compat.CompatFoldFixture.WORLD_CHUNKS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFolds;

import net.minecraft.world.level.ChunkPos;

class SableChunkKeysTest {
    private static final int WIDTH_CHUNKS = WORLD_CHUNKS * 2;

    private static final ChunkPos INSIDE = new ChunkPos(-10, 3);
    private static final ChunkPos ONE_LAP_ON = new ChunkPos(-10 + WIDTH_CHUNKS, 3 - WIDTH_CHUNKS);

    @Test
    void aChunkIsHeldUnderEveryNeighboringLap() {
        List<ChunkPos> aliases = SableChunkKeys.rawAliases(PER_AXIS, INSIDE);
        assertEquals(8, aliases.size(), "a torus names a chunk once in each lap around it");
        assertTrue(aliases.contains(ONE_LAP_ON), "the copy one lap on is missing");
    }

    @Test
    void aShapeWithoutAPeriodHasNoAliases() {
        assertEquals(List.of(), SableChunkKeys.rawAliases(WorldFolds.NOOP, INSIDE));
        assertEquals(List.of(), SableChunkKeys.rawAliases(MapFolds.cuboid(2, 3, 2), INSIDE));
    }

    @Test
    void aChunkOneLapOnIsKeyedByThePhysicalChunk() {
        assertEquals(INSIDE, SableChunkKeys.physical(PER_AXIS, ONE_LAP_ON));
    }

    @Test
    void aChunkInsideTheBoundsKeepsItsName() {
        assertEquals(INSIDE, SableChunkKeys.physical(PER_AXIS, INSIDE));
    }

    @Test
    void anUnwrappedLevelKeysByTheRawChunk() {
        assertSame(ONE_LAP_ON, SableChunkKeys.physical(WorldFolds.NOOP, ONE_LAP_ON));
    }

    @Test
    void aKeyOneLapOnIsFoldedToThePhysicalKey() {
        assertEquals(ChunkPos.asLong(-10, 3), SableChunkKeys.physical(PER_AXIS, ChunkPos.asLong(-10 + WIDTH_CHUNKS, 3 - WIDTH_CHUNKS)));
    }

    @Test
    void aKeyInsideTheBoundsKeepsItsValue() {
        assertEquals(ChunkPos.asLong(-10, 3), SableChunkKeys.physical(PER_AXIS, ChunkPos.asLong(-10, 3)));
    }

    @Test
    void anUnwrappedLevelKeepsTheRawKey() {
        long raw = ChunkPos.asLong(-10 + WIDTH_CHUNKS, 3 - WIDTH_CHUNKS);
        assertEquals(raw, SableChunkKeys.physical(WorldFolds.NOOP, raw));
    }
}
