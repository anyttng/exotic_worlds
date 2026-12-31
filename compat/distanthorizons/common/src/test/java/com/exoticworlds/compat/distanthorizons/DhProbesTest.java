package com.exoticworlds.compat.distanthorizons;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.seibel.distanthorizons.core.pos.DhSectionPos;
import com.seibel.distanthorizons.core.pos.blockPos.DhBlockPos;

import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;

class DhProbesTest {
    private static final int WIDTH_CHUNKS = 64;
    private static final int WIDTH_BLOCKS = WIDTH_CHUNKS * 16;

    private static DhLattice cylinder() {
        AxisBounds.Looped looped = new AxisBounds.Looped(0, WIDTH_CHUNKS);
        return DhLattice.of(WorldFolds.of(
                ShapeFixtures.torus(new WorldLoopBounds(looped, AxisBounds.Unbounded.INSTANCE))));
    }

    @BeforeEach
    void openTheGates() {
        DhProbes.resetKeyGates();
    }

    @Test
    void theKeyPeriodLineSurvivesACylinder() {
        assertDoesNotThrow(() -> DhProbes.keyPeriod(cylinder(), DhKeys.LEAF));
    }

    @Test
    void theLoopingAxisNamesItsWidthAndTheOtherSaysNone() {
        DhLattice lattice = cylinder();
        assertEquals(String.valueOf(WIDTH_BLOCKS), DhProbes.widthValue(lattice.fold(), Direction.Axis.X));
        assertEquals("none", DhProbes.widthValue(lattice.fold(), Direction.Axis.Z));
    }

    @Test
    void theFirstFoldedKeyOfATypeIsLoggedAndTheSecondIsNot() {
        DhLattice lattice = cylinder();
        DhKeys.foldChunk(lattice, new ChunkPos(WIDTH_CHUNKS, 1));
        DhKeys.foldChunk(lattice, new ChunkPos(WIDTH_CHUNKS + 3, 2));
        assertEquals(1, DhProbes.getFoldedKeyLines(DhProbes.Key.CHUNK));
    }

    @Test
    void aKeyInsideTheWorldIsCountedAndNeverLogged() {
        DhLattice lattice = cylinder();
        DhKeys.foldChunk(lattice, new ChunkPos(1, 1));
        DhKeys.foldChunk(lattice, new ChunkPos(2, 2));
        assertEquals(2, DhProbes.getUnchangedKeys(DhProbes.Key.CHUNK));
        assertEquals(0, DhProbes.getFoldedKeyLines(DhProbes.Key.CHUNK));
    }

    @Test
    void theUnchangedCountRidesTheFoldedLine() {
        DhLattice lattice = cylinder();
        DhKeys.foldChunk(lattice, new ChunkPos(1, 1));
        DhKeys.foldChunk(lattice, new ChunkPos(2, 2));
        DhKeys.foldChunk(lattice, new ChunkPos(WIDTH_CHUNKS, 1));
        assertEquals("[ew/dh-compat] folded_key key_type=chunk raw=64,1 folded=0,1 unchanged_keys=2",
                DhProbes.foldedKeyLine(DhProbes.Key.CHUNK, "64,1", "0,1"));
    }

    @Test
    void eachKeyTypeKeepsItsOwnGate() {
        DhLattice lattice = cylinder();
        int sectionsPerWorld = WIDTH_BLOCKS / DhFold.sectionWidthBlocks(DhKeys.LEAF);
        DhKeys.foldSection(lattice, DhSectionPos.encode(DhKeys.LEAF, sectionsPerWorld, 1));
        assertEquals(1, DhProbes.getFoldedKeyLines(DhProbes.Key.SECTION));
        assertEquals(0, DhProbes.getFoldedKeyLines(DhProbes.Key.CHUNK));
        assertEquals(0, DhProbes.getFoldedKeyLines(DhProbes.Key.BEACON));
    }

    @Test
    void aBeaconKeyIsNamedInBlocks() {
        assertEquals("1024,64,1", DhProbes.beaconValue(new DhBlockPos(WIDTH_BLOCKS, 64, 1)));
    }

    @Test
    void aChunkKeyIsNamedInChunks() {
        assertEquals("64,1", DhProbes.chunkValue(WIDTH_CHUNKS, 1));
    }

    @Test
    void theSeamSqlLineNamesItsSiteAndWhetherDhsDistanceWasFound() {
        assertEquals("[ew/dh-compat] seam_sql site=regen_count matched=false",
                DhProbes.seamSqlLine(DhSeamSql.Site.REGEN_COUNT, false));
    }
}
