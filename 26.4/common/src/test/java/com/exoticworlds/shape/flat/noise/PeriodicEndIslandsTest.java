package com.exoticworlds.shape.flat.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.feature.noise.NoiseOffsets;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.noise.EndIslandHeights;
import com.exoticworlds.engine.noise.FoldedCompileContext;
import com.exoticworlds.engine.noise.FoldedSamplers;
import com.exoticworlds.engine.noise.NoiseRouterFields;
import com.exoticworlds.engine.noise.NoiseScaleLadder;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.generator.EndIslandFunction;
import net.minecraft.world.level.levelgen.densityfunction.op.upscale.Upscaler;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

class PeriodicEndIslandsTest {
    private static final long SEED = 0x0153EL;
    private static final int SAMPLES = 512;
    private static final int ISLAND_NOISE_SKIP = 17292;

    private static final int SWEEP_REACH_BLOCKS = 13 * 16;
    private static final int MAIN_ISLAND_REACH_BLOCKS = 96;
    private static final int UNBOUNDED_SPAN_BLOCKS = 4096;
    private static final float NO_ISLAND_HEIGHT = -100.0F;
    private static final float MAIN_ISLAND_PEAK_HEIGHT = 100.0F;
    private static final float MAX_HEIGHT_VALUE = 80.0F;
    private static final String ONLY_THE_END_ISLAND_RANDOM = "the End islands draw only the End island random";

    private static final PeriodicFold TORUS = PeriodicFolds.of(
            ShapeFixtures.torus(ShapeFixtures.loopedBounds(-128, 128, -96, 96)));
    private static final PeriodicFold CYLINDER = PeriodicFolds.of(ShapeFixtures.cylinder(
            new WorldLoopBounds(new AxisBounds.Looped(-128, 128), AxisBounds.Unbounded.INSTANCE)));

    private static final List<PeriodicFold> WRAPPED_X = List.of(TORUS, CYLINDER);
    private static final List<PeriodicFold> WRAPPED_Z = List.of(TORUS);

    private static final SimplexNoise ISLAND_NOISE = islandNoise();

    private static final DensityFunction.CompileContext SEEDED = new DensityFunction.CompileContext() {
        @Override
        public Noise createNoiseSampler(Holder<NormalNoise> parameters) {
            throw new UnsupportedOperationException(ONLY_THE_END_ISLAND_RANDOM);
        }

        @Override
        public RandomSource createRandom(Identifier seed) {
            throw new UnsupportedOperationException(ONLY_THE_END_ISLAND_RANDOM);
        }

        @Override
        @Deprecated
        public RandomSource createEndIslandRandom() {
            return new LegacyRandomSource(SEED);
        }

        @Override
        public Upscaler.Cache upscalerCache() {
            throw new UnsupportedOperationException(ONLY_THE_END_ISLAND_RANDOM);
        }

        @Override
        public VerticalAnchor.Context verticalAnchors() {
            throw new UnsupportedOperationException(ONLY_THE_END_ISLAND_RANDOM);
        }
    };

    private static SimplexNoise islandNoise() {
        RandomSource random = new LegacyRandomSource(SEED);
        random.consumeCount(ISLAND_NOISE_SKIP);
        return new SimplexNoise(random, true);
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
                    float folded = outerHeight(fold, x, z);
                    assertEquals(outerHeight(PeriodicFolds.NOOP, x, z), folded,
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
            DensitySampler vanilla = new EndIslandFunction().compileSampler(SEEDED);
            Random random = new Random(SEED);
            int hits = 0;
            for (int i = 0; i < SAMPLES; i++) {
                int x = random.nextInt(UNBOUNDED_SPAN_BLOCKS);
                int z = random.nextInt(UNBOUNDED_SPAN_BLOCKS);
                float height = outerHeight(PeriodicFolds.NOOP, x, z);
                assertEquals(vanilla.sampleValue(SamplerContext.EMPTY_UNCACHED, x, 0, z),
                        (float) EndIslandHeights.density(height), () -> "at (" + x + ", " + z + ")");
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
                float base = outerHeight(SKEWED, x, z);
                for (int[] copy : COPIES) {
                    assertEquals(base, outerHeight(SKEWED, x + copy[0],
                            z + copy[1]), () -> "outer islands at (" + x + ", " + z + ") vs its copy " + copy[0]
                                    + ", " + copy[1]);
                }
                hits += base > NO_ISLAND_HEIGHT ? 1 : 0;
            }

            assertStoodOnIslands(hits, "across the seams of a skewed lattice");
        }

        @Test
        void theMainIslandIsTheSameAtEveryDeckCopy() {
            DensitySampler distance = FoldedSamplers.distanceToPoint(
                    new FoldedCompileContext(SEEDED, SKEWED, LevelStem.END, List.of(), new NoiseOffsets(), NoiseScaleLadder.NONE,
                            NoiseRouterFields.NONE),
                    Vec3i.ZERO, DistanceMetric.EUCLIDEAN);
            Random random = new Random(SEED);
            for (int i = 0; i < SAMPLES; i++) {
                int x = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                int z = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                float base = distance.sampleValue(SamplerContext.EMPTY_UNCACHED, x, 0, z);
                assertTrue(base < MAIN_ISLAND_PEAK_HEIGHT - NO_ISLAND_HEIGHT,
                        () -> "the main island does not reach (" + x + ", " + z + ")");
                for (int[] copy : COPIES) {
                    assertEquals(base, distance.sampleValue(SamplerContext.EMPTY_UNCACHED, x + copy[0], 0,
                            z + copy[1]), () -> "main island at (" + x + ", " + z + ") vs its copy " + copy[0]
                                    + ", " + copy[1]);
                }
            }
        }
    }

    @Nested
    class GoldenValues {
        private static final long FNV_OFFSET = 0xCBF29CE484222325L;
        private static final long FNV_PRIME = 0x100000001B3L;

        @Test
        void outerIslandsKeepTheirValuesOnEveryFlatShape() {
            long hash = FNV_OFFSET;
            for (PeriodicFold fold : List.of(TORUS, CYLINDER, SkewedLattice.SKEWED)) {
                DensitySampler islands = FoldedSamplers.endIslands(new FoldedCompileContext(SEEDED, fold, LevelStem.END,
                        List.of(), new NoiseOffsets(), NoiseScaleLadder.NONE, NoiseRouterFields.NONE));
                Random random = new Random(SEED);
                int hits = 0;
                for (int i = 0; i < SAMPLES; i++) {
                    int x = anyBlock(random, fold.getBlockLattice().getX());
                    int z = anyBlock(random, fold.getBlockLattice().getZ());
                    float density = islands.sampleValue(SamplerContext.EMPTY_UNCACHED, x, 0, z);
                    hash = (hash ^ Float.floatToRawIntBits(density)) * FNV_PRIME;
                    hits += density > (float) EndIslandHeights.density(NO_ISLAND_HEIGHT) ? 1 : 0;
                }

                assertStoodOnIslands(hits, "in " + fold);
            }

            assertEquals(0x70197C4FE16BC2A9L, hash);
        }
    }

    private static void mainIslandRepeats(List<PeriodicFold> folds, Direction.Axis axis) {
        Random random = new Random(SEED);
        for (PeriodicFold fold : folds) {
            int widthBlocks = fold.getBlockLattice().getAxis(axis).domainLength;
            for (int i = 0; i < SAMPLES; i++) {
                int along = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                int across = random.nextInt(2 * MAIN_ISLAND_REACH_BLOCKS) - MAIN_ISLAND_REACH_BLOCKS;
                float base = mainIslandHeight(fold, axis, along, across);
                String where = axis + "=" + along + " vs " + axis + "=" + (along + widthBlocks) + ", across " + across
                        + " in " + fold;
                assertTrue(base > NO_ISLAND_HEIGHT, () -> "the main island does not reach " + where);
                assertEquals(base, mainIslandHeight(fold, axis, along + widthBlocks, across), () -> "main island at " + where);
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
                ? outerHeight(fold, along, across)
                : outerHeight(fold, across, along);
    }

    private static float outerHeight(PeriodicFold fold, int blockX, int blockZ) {
        return new PeriodicEndIslands(fold.getChunkLattice(), ISLAND_NOISE).outerHeightValue(blockX, blockZ);
    }

    private static float mainIslandHeight(WorldFold fold, Direction.Axis axis, int along, int across) {
        DensitySampler distance = FoldedSamplers.distanceToPoint(
                new FoldedCompileContext(SEEDED, fold, LevelStem.END, List.of(), new NoiseOffsets(), NoiseScaleLadder.NONE,
                        NoiseRouterFields.NONE),
                Vec3i.ZERO, DistanceMetric.EUCLIDEAN);
        float blocks = axis == Direction.Axis.X
                ? distance.sampleValue(SamplerContext.EMPTY_UNCACHED, along, 0, across)
                : distance.sampleValue(SamplerContext.EMPTY_UNCACHED, across, 0, along);
        return Math.clamp(MAIN_ISLAND_PEAK_HEIGHT - blocks, NO_ISLAND_HEIGHT, MAX_HEIGHT_VALUE);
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
