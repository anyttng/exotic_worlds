package com.exoticworlds.shape.feature.guaranteednethercomplexes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.gen.StructurePick;
import com.exoticworlds.core.gen.StructureStartSet;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;

class NetherComplexStartsTest {
    private static final int WIDTH_CHUNKS = 16;
    private static final int SEPARATION = 4;
    private static final PeriodicFold SMALLEST_NETHER =
            PeriodicFold.of(WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS))));

    private record NetherComplexesOn(WorldFold fold) implements StructureStartSet {
        @Override
        public WorldFold getFold() {
            return this.fold;
        }

        @Override
        public ShapeOptions getOptions() {
            return ShapeOptions.DEFAULT;
        }

        @Override
        public ResourceKey<LevelStem> getDimension() {
            return LevelStem.NETHER;
        }

        @Override
        public Holder<StructureSet> getStructureSet() {
            return Holder.Reference.createStandAlone(new HolderOwner<>() {
            }, BuiltinStructureSets.NETHER_COMPLEXES);
        }

        @Override
        public List<StructurePick> getPicks() {
            throw new AssertionError("a shape without a period was asked for its picks");
        }

        @Override
        public boolean canStart(Holder<Structure> structure, ChunkPos chunk) {
            throw new AssertionError("a shape without a period was asked about " + chunk);
        }
    }

    @Test
    void takesTheOriginWhenNothingStandsNearIt() {
        assertEquals(new ChunkPos(0, 0), NetherComplexStarts.firstFree(SMALLEST_NETHER, chunk -> true, List.of(),
                SEPARATION));
    }

    @Test
    void neverAsksAboutAChunkWithinTheSeparationThroughTheSeam() {
        List<ChunkPos> taken = List.of(new ChunkPos(7, 0), new ChunkPos(-2, -8));
        List<ChunkPos> asked = new ArrayList<>();

        ChunkPos chosen = NetherComplexStarts.firstFree(SMALLEST_NETHER, chunk -> {
            asked.add(chunk);
            return chunk.equals(new ChunkPos(-4, 4));
        }, taken, SEPARATION);

        assertEquals(new ChunkPos(-4, 4), chosen);
        assertFalse(asked.isEmpty());
        for (ChunkPos chunk : asked) {
            for (ChunkPos other : taken) {
                int gapChunks = Math.max(gapChunks(ChunkPositions.getX(chunk), ChunkPositions.getX(other)),
                        gapChunks(ChunkPositions.getZ(chunk), ChunkPositions.getZ(other)));
                assertTrue(gapChunks >= SEPARATION, chunk + " was asked about, " + gapChunks + " chunks from " + other);
            }
        }
    }

    @Test
    void asksAboutEveryChunkOnceAndAnswersNullWhereNoneTakesIt() {
        List<ChunkPos> asked = new ArrayList<>();

        assertNull(NetherComplexStarts.firstFree(SMALLEST_NETHER, chunk -> {
            asked.add(chunk);
            return false;
        }, List.of(), SEPARATION));

        assertEquals(WIDTH_CHUNKS * WIDTH_CHUNKS, asked.size());
        assertEquals(WIDTH_CHUNKS * WIDTH_CHUNKS, new HashSet<>(asked).size());
        assertTrue(asked.stream().noneMatch(chunk -> ChunkPositions.getX(chunk) < -WIDTH_CHUNKS / 2
                || ChunkPositions.getX(chunk) >= WIDTH_CHUNKS / 2
                || ChunkPositions.getZ(chunk) < -WIDTH_CHUNKS / 2
                || ChunkPositions.getZ(chunk) >= WIDTH_CHUNKS / 2));
    }

    @Test
    void aShapeWithoutAPeriodGetsNoStarts() {
        assertEquals(List.of(),
                NetherComplexStarts.starts(new NetherComplexesOn(WorldFolds.of(new CuboidShape(16, 16, 16)))));
    }

    private static int gapChunks(int from, int to) {
        int gapChunks = Math.floorMod(to - from, WIDTH_CHUNKS);
        return Math.min(gapChunks, WIDTH_CHUNKS - gapChunks);
    }
}
