package com.exoticworlds.shape.flat.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.deck.DeckGroupFold;
import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.core.fold.PeriodicFolds;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.world.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.world.WorldLoopBounds;
import com.exoticworlds.core.world.WorldLoopBounds.AxisBounds;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.engine.noise.EndIslandHeights;

import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

class PeriodicEndIslandsTest {
    private static final long SEED = 0x0153EL;
    private static final int SAMPLES = 512;
    private static final int ISLAND_NOISE_SKIP = 17292;

    private static final int SWEEP_REACH_BLOCKS = 13 * 16;
    private static final int MAIN_ISLAND_REACH_BLOCKS = 96;
    private static final int UNBOUNDED_SPAN_BLOCKS = 4096;
    private static final float NO_ISLAND_HEIGHT = -100.0F;

    private static final PeriodicFold TORUS = PeriodicFolds.of(
            ShapeFixtures.torus(ShapeFixtures.loopedBounds(-128, 128, -96, 96)));
    private static final PeriodicFold CYLINDER = PeriodicFolds.of(ShapeFixtures.cylinder(
            new WorldLoopBounds(new AxisBounds.Looped(-128, 128), AxisBounds.Unbounded.INSTANCE)));

    private static final List<PeriodicFold> WRAPPED_X = List.of(TORUS, CYLINDER);
    private static final List<PeriodicFold> WRAPPED_Z = List.of(TORUS);

    private static final SimplexNoise ISLAND_NOISE = islandNoise();

    private static SimplexNoise islandNoise() {
        RandomSource random = new LegacyRandomSource(SEED);
        random.consumeCount(ISLAND_NOISE_SKIP);
        return new SimplexNoise(random);
    }

    @Nested
    class InsideTheDomain {
        @Test
        void aWrappedFoldReadsLikeNoFoldWhereTheSweepStaysClearOfTheSeam() {
            Random random = new Random(SEED);
            for (PeriodicFold fold : WRAPPED_X) {
                int hits = 0;
                for (int i = 0; i < SAMPLES; i++) {
                    int x = clearOfSeam(random, fold.getBlockLattice().getX());
                    int z = clearOfSeam(random, fold.getBlockLattice().getZ());
                    float folded = heightValue(fold, x, z);
                    assertEquals(heightValue(PeriodicFolds.NOOP, x, z), folded,
                            () -> "at (" + x + ", " + z + ") in " + fold);
                    hits += folded > NO_ISLAND_HEIGHT ? 1 : 0;
                }

                assertStoodOnIslands(hits, "inside " + fold);
            }
        }
    }

    @Nested
    class XAxis {
        @Test
        void theMainIslandRepeatsOneWorldWidthAway() {
            mainIslandRepeats(WRAPPED_X, Direction.Axis.X);
        }

        @Test
        void outerIslandsRepeatOneWorldWidthAwayAcrossTheSeam() {
            outerIslandsRepeat(WRAPPED_X, Direction.Axis.X);
        }
    }

    @Nested
    class ZAxis {
        @Test
        void theMainIslandRepeatsOneWorldWidthAway() {
            mainIslandRepeats(WRAPPED_Z, Direction.Axis.Z);
        }

        @Test
        void outerIslandsRepeatOneWorldWidthAwayAcrossTheSeam() {
            outerIslandsRepeat(WRAPPED_Z, Direction.Axis.Z);
        }
    }

    @Nested
    class VanillaParity {
        @Test
        void noFoldReproducesVanillaInTheNonNegativeQuadrant() {
            DensityFunction vanilla = DensityFunctions.endIslands(SEED);
            Random random = new Random(SEED);
            int hits = 0;
            for (int i = 0; i < SAMPLES; i++) {
                int x = random.nextInt(UNBOUNDED_SPAN_BLOCKS);
                int z = random.nextInt(UNBOUNDED_SPAN_BLOCKS);
                float height = heightValue(PeriodicFolds.NOOP, x, z);
                assertEquals(vanilla.compute(new DensityFunction.SinglePointContext(x, 0, z)),
                        EndIslandHeights.density(height), () -> "at (" + x + ", " + z + ")");
                hits += height > NO_ISLAND_HEIGHT ? 1 : 0;
            }

            assertStoodOnIslands(hits, "in the non-negative quadrant");
        }
    }

    @Nested
    class SkewedLattice {
        private static final PeriodicFold SKEWED = new DeckGroupFold(
                FlatShape.latticeTorus(ShapeFixtures.loopedBounds(-128, 128, -96, 96), 37), ShapeOptions.DEFAULT);

        private static final TranslationLattice LATTICE = SKEWED.getBlockLattice();

        private static final int[][] COPIES = {
                {LATTICE.getX().domainLength, 0},
                {LATTICE.getSkew(), LATTICE.getZ().domainLength},
                {LATTICE.getSkew() - LATTICE.getX().domainLength, LATTICE.getZ().domainLength},
                {-LATTICE.getSkew(), -LATTICE.getZ().domainLength}};

        @Test
        void outerIslandsAreTheSameAtEveryDeckCopyAcrossTheSeams() {
            Random random = new Random(SEED);
            int hits = 0;
            for (int i = 0; i < SAMPLES; i++) {
                int x = LATTICE.getX().lowerBound - SWEEP_REACH_BLOCKS + random.nextInt(2 * SWEEP_REACH_BLOCKS);
                int z = LATTICE.getZ().lowerBound - SWEEP_REACH_BLOCKS + random.nextInt(2 * SWEEP_REACH_BLOCKS);
                float base = heightValue(SKEWED, x, z);
                for (int[] copy : COPIES) {
                    assertEquals(base, heightValue(SKEWED, x + copy[0],
                            z + copy[1]), () -> "outer islands at (" + x + ", " + z + ") vs its copy " + copy[0]
                                    + ", " + copy[1]);
                }
                hits += base > NO_ISLAND_HEIGHT ? 1 : 0;
            }

            assertStoodOnIslands(hits, "across the seams of a skewed lattice");
        }

        @Test
        void theMainIslandIsTheSameAtEveryDeckCopy() {
            Random random = new Random(SEED);
            for (int i = 0; i < SAMPLES; i++) {
                int x = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                int z = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                float base = heightValue(SKEWED, x, z);
                assertTrue(base > NO_ISLAND_HEIGHT, () -> "the main island does not reach (" + x + ", " + z + ")");
                for (int[] copy : COPIES) {
                    assertEquals(base, heightValue(SKEWED, x + copy[0],
                            z + copy[1]), () -> "main island at (" + x + ", " + z + ") vs its copy " + copy[0]
                                    + ", " + copy[1]);
                }
            }
        }
    }

    private static void mainIslandRepeats(List<PeriodicFold> folds, Direction.Axis axis) {
        Random random = new Random(SEED);
        for (PeriodicFold fold : folds) {
            int widthBlocks = fold.getBlockLattice().getAxis(axis).domainLength;
            for (int i = 0; i < SAMPLES; i++) {
                int along = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                int across = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                float base = height(fold, axis, along, across);
                String where = axis + "=" + along + " vs " + axis + "=" + (along + widthBlocks) + ", across " + across
                        + " in " + fold;
                assertTrue(base > NO_ISLAND_HEIGHT, () -> "the main island does not reach " + where);
                assertEquals(base, height(fold, axis, along + widthBlocks, across), () -> "main island at " + where);
            }
        }
    }

    private static void outerIslandsRepeat(List<PeriodicFold> folds, Direction.Axis axis) {
        Random random = new Random(SEED);
        for (PeriodicFold fold : folds) {
            WrapDomain domain = fold.getBlockLattice().getAxis(axis);
            WrapDomain other = fold.getBlockLattice()
                    .getAxis(axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            int hits = 0;
            for (int i = 0; i < SAMPLES; i++) {
                int along = domain.lowerBound - SWEEP_REACH_BLOCKS + random.nextInt(2 * SWEEP_REACH_BLOCKS);
                int across = anyBlock(random, other);
                float base = height(fold, axis, along, across);
                assertEquals(base, height(fold, axis, along + domain.domainLength, across),
                        () -> "outer islands at " + axis + "=" + along + " vs " + axis + "="
                                + (along + domain.domainLength) + ", across " + across + " in " + fold);
                hits += base > NO_ISLAND_HEIGHT ? 1 : 0;
            }

            assertStoodOnIslands(hits, "across the " + axis + " seam of " + fold);
        }
    }

    private static float height(PeriodicFold fold, Direction.Axis axis, int along, int across) {
        return axis == Direction.Axis.X
                ? heightValue(fold, along, across)
                : heightValue(fold, across, along);
    }

    private static float heightValue(PeriodicFold fold, int blockX, int blockZ) {
        FlatNoise noise = new FlatNoise(fold);
        return Math.max(noise.getMainIslandHeight(blockX, blockZ),
                noise.createEndIslandField(ISLAND_NOISE).outerHeightValue(blockX, blockZ));
    }

    private static int clearOfSeam(Random random, WrapDomain domain) {
        if (!domain.isLooped()) {
            return anyBlock(random, domain);
        }

        return domain.lowerBound + SWEEP_REACH_BLOCKS + random.nextInt(domain.domainLength - 2 * SWEEP_REACH_BLOCKS);
    }

    private static int anyBlock(Random random, WrapDomain domain) {
        if (!domain.isLooped()) {
            return random.nextInt(UNBOUNDED_SPAN_BLOCKS) - UNBOUNDED_SPAN_BLOCKS / 2;
        }

        return domain.lowerBound + random.nextInt(domain.domainLength);
    }

    private static void assertStoodOnIslands(int hits, String where) {
        assertTrue(hits > 0, () -> "no sample " + where + " stood on an island, so every comparison read the void");
    }
}
