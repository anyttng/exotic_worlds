package com.exoticworlds.shape.feature.guaranteedstructures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.gen.AddedStart;
import com.exoticworlds.core.gen.StructurePick;
import com.exoticworlds.core.gen.StructureStartSet;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.registry.ResourceKeys;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

class GuaranteedStartsTest {
    private static final int WIDTH_CHUNKS = 16;
    private static final int SEPARATION = 4;
    private static final PeriodicFold SMALLEST_NETHER =
            PeriodicFold.of(WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS))));

    private static final Holder<Structure> CHOSEN = holder("example_mod:chosen");
    private static final Holder<Structure> OTHER = holder("example_mod:other");
    private static final ChosenStructures CHOICE = ChosenStructures.NONE.with(CHOSEN.unwrapKey().orElseThrow(), true);

    private record Reading(WorldFold fold, int separation, List<StructurePick> picks, Predicate<ChunkPos> canStart,
            boolean hasBiome, Map<Holder<Structure>, Boolean> reported) implements StructureStartSet {
        private Reading(WorldFold fold, int separation, List<StructurePick> picks, Predicate<ChunkPos> canStart) {
            this(fold, separation, picks, canStart, true, new HashMap<>());
        }

        private Reading withoutBiome() {
            return new Reading(this.fold, this.separation, this.picks, this.canStart, false, new HashMap<>());
        }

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
            return Holder.direct(new StructureSet(
                    List.of(StructureSet.entry(OTHER), StructureSet.entry(CHOSEN)),
                    new RandomSpreadStructurePlacement(SEPARATION + 1, this.separation, RandomSpreadType.LINEAR, 0)));
        }

        @Override
        public List<StructurePick> getPicks() {
            return this.picks;
        }

        @Override
        public boolean hasBiomeFor(Holder<Structure> structure) {
            return this.hasBiome;
        }

        @Override
        public boolean canStart(Holder<Structure> structure, ChunkPos chunk) {
            assertEquals(CHOSEN, structure);
            return this.canStart.test(chunk);
        }

        @Override
        public void reportGuarantee(Holder<Structure> structure, boolean isStanding) {
            this.reported.put(structure, isStanding);
        }
    }

    private static Holder<Structure> holder(String id) {
        return Holder.Reference.createStandAlone(new HolderOwner<>() {
        }, ResourceKeys.tryParse(Registries.STRUCTURE, id));
    }

    @Test
    void takesTheOriginWhenNothingStandsNearIt() {
        assertEquals(new ChunkPos(0, 0), GuaranteedStarts.firstFree(SMALLEST_NETHER, chunk -> true, List.of(),
                SEPARATION));
    }

    @Test
    void neverAsksAboutAChunkWithinTheSeparationThroughTheSeam() {
        List<ChunkPos> taken = List.of(new ChunkPos(7, 0), new ChunkPos(-2, -8));
        List<ChunkPos> asked = new ArrayList<>();

        ChunkPos chosen = GuaranteedStarts.firstFree(SMALLEST_NETHER, chunk -> {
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

        assertNull(GuaranteedStarts.firstFree(SMALLEST_NETHER, chunk -> {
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
        Reading cuboid = new Reading(WorldFolds.of(new CuboidShape(16, 16, 16)), SEPARATION, List.of(), chunk -> true);

        assertEquals(List.of(), GuaranteedStarts.starts(cuboid, CHOICE));
        assertEquals(Map.of(), cuboid.reported());
    }

    @Test
    void onlyAChosenStructureNoPickStartsIsAdded() {
        Reading missing = new Reading(SMALLEST_NETHER, SEPARATION, List.of(), chunk -> true);
        Reading standing = new Reading(SMALLEST_NETHER, SEPARATION,
                List.of(new StructurePick(new ChunkPos(3, 3), Optional.of(CHOSEN))), chunk -> true);

        assertEquals(List.of(new AddedStart(CHOSEN, new ChunkPos(0, 0))), GuaranteedStarts.starts(missing, CHOICE));
        assertEquals(List.of(), GuaranteedStarts.starts(standing, CHOICE));
        assertEquals(List.of(), GuaranteedStarts.starts(missing, ChosenStructures.NONE));
        assertEquals(Map.of(CHOSEN, true), missing.reported());
        assertEquals(Map.of(CHOSEN, true), standing.reported());
    }

    @Test
    void aSetWithoutASeparationStillLeavesAPickedChunkAlone() {
        ChunkPos picked = new ChunkPos(0, 0);
        Reading set = new Reading(SMALLEST_NETHER, 0, List.of(new StructurePick(picked, Optional.of(OTHER))),
                chunk -> true);

        List<AddedStart> starts = GuaranteedStarts.starts(set, CHOICE);

        assertEquals(1, starts.size());
        assertNotEquals(picked, starts.getFirst().chunk());
    }

    @Test
    void aStructureNoChunkTakesIsReportedAsNotStanding() {
        Reading set = new Reading(SMALLEST_NETHER, SEPARATION, List.of(), chunk -> false);

        assertEquals(List.of(), GuaranteedStarts.starts(set, CHOICE));
        assertEquals(Map.of(CHOSEN, false), set.reported());
    }

    @Test
    void aStructureTheDimensionHasNoBiomeForIsNeitherSearchedNorReported() {
        Reading set = new Reading(SMALLEST_NETHER, SEPARATION, List.of(), chunk -> {
            throw new AssertionError("a structure without a biome was asked about " + chunk);
        }).withoutBiome();

        assertEquals(List.of(), GuaranteedStarts.starts(set, CHOICE));
        assertEquals(Map.of(), set.reported());
    }

    private static int gapChunks(int from, int to) {
        int gapChunks = Math.floorMod(to - from, WIDTH_CHUNKS);
        return Math.min(gapChunks, WIDTH_CHUNKS - gapChunks);
    }
}
