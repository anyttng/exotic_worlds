package com.exoticworlds.shape.cuboid.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Locale;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;

import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;

class CuboidSimplexCalibrationTest {
    private static final long SEED = 0x1599L;
    private static final int FACE_CHUNKS = 64;
    private static final int REALIZATIONS = 8;
    private static final double TOLERANCE = 0.03;

    private static final double LINE_SCALE = NoiseConstants.HEIGHT_TEMPERATURE_SCALE;
    private static final double STEP_UNITS = 0.01;
    private static final int LINES_PER_FACE = 16;
    private static final double FIRST_LINE_BLOCKS = 7.3;

    private static final int GRID_STEP_BLOCKS = 8;
    private static final double LARGE_VARIATION_AMPLITUDE = 7.0;
    private static final double ICE_PATCH_THRESHOLD = 0.3;
    private static final double SMALL_VARIATION_THRESHOLD = 0.8;

    private static final List<Integer> LEAF_OCTAVES = List.of(0);
    private static final List<Integer> FROZEN_OCTAVES = List.of(-2, -1, 0);

    private static final CuboidAtlas ATLAS = CuboidAtlas.of(FACE_CHUNKS, FACE_CHUNKS, FACE_CHUNKS, 0, 0);
    private static final WorldFold FOLD = CuboidFixtures.cuboidFold(ATLAS);

    private interface Field {
        double at(double blockX, double blockZ);
    }

    private static final class Moments {
        private double squares;

        private long samples;

        private long crossings;

        private double units;

        void line(Field field, CuboidFace face, double z) {
            double stepBlocks = STEP_UNITS / LINE_SCALE;
            int steps = (int) (face.widthBlocks() / stepBlocks);
            double previous = field.at(face.minBlockX(), z);
            for (int step = 1; step < steps; step++) {
                double value = field.at(face.minBlockX() + step * stepBlocks, z);
                this.squares += value * value;
                this.samples++;
                if ((value > 0.0) != (previous > 0.0)) {
                    this.crossings++;
                }

                previous = value;
            }

            this.units += steps * STEP_UNITS;
        }

        void lines(Field field) {
            for (CuboidFace face : ATLAS.faces()) {
                double spacing = (face.depthBlocks() - 2.0 * FIRST_LINE_BLOCKS) / LINES_PER_FACE;
                for (int line = 0; line < LINES_PER_FACE; line++) {
                    line(field, face, face.minBlockZ() + FIRST_LINE_BLOCKS + line * spacing);
                }
            }
        }

        double deviation() {
            return Math.sqrt(this.squares / this.samples);
        }

        double crossingsPerUnit() {
            return this.crossings / this.units;
        }
    }

    private static final class Shares {
        private long points;

        private long underIce;

        private long underSmall;

        private long patches;

        void add(double large, double edge, double small) {
            boolean isIce = large + edge < ICE_PATCH_THRESHOLD;
            boolean isSmallUnder = small < SMALL_VARIATION_THRESHOLD;
            this.points++;
            this.underIce += isIce ? 1 : 0;
            this.underSmall += isSmallUnder ? 1 : 0;
            this.patches += isIce && isSmallUnder ? 1 : 0;
        }

        double underIce() {
            return (double) this.underIce / this.points;
        }

        double underSmall() {
            return (double) this.underSmall / this.points;
        }

        double patches() {
            return (double) this.patches / this.points;
        }

        String against(Shares vanilla) {
            return String.format(Locale.ROOT, "stand-in / vanilla: under the ice threshold %.4f / %.4f, "
                    + "under the small threshold %.4f / %.4f, ice patches %.4f / %.4f", underIce(),
                    vanilla.underIce(), underSmall(), vanilla.underSmall(), patches(), vanilla.patches());
        }
    }

    private record Frozen(PerlinSimplexNoise large, PerlinSimplexNoise info) {
        static Frozen of(Random seeds) {
            return new Frozen(noise(seeds.nextLong(), FROZEN_OCTAVES), noise(seeds.nextLong(), LEAF_OCTAVES));
        }
    }

    private static PerlinSimplexNoise noise(long seed, List<Integer> octaves) {
        return new PerlinSimplexNoise(new WorldgenRandom(new LegacyRandomSource(seed)), octaves);
    }

    private static double scaled(PerlinSimplexNoise noise, double scale, double x, double z) {
        try (Context.ScaleScope scope = GenerationFoldContext.getContext().withScale(scale)) {
            return noise.getValue(x, z, false);
        }
    }

    @Test
    void theStandInSpreadsAndCrossesZeroLikeVanillaSimplex() {
        Random seeds = new Random(SEED);
        Moments vanilla = new Moments();
        Moments standIn = new Moments();
        for (int realization = 0; realization < REALIZATIONS; realization++) {
            PerlinSimplexNoise leaf = noise(seeds.nextLong(), LEAF_OCTAVES);
            vanilla.lines((x, z) -> leaf.getValue(x * LINE_SCALE, z * LINE_SCALE, false));
            GenerationFoldContext.runWithFold(FOLD, () -> {
                try (Context.ScaleScope scope = GenerationFoldContext.getContext().withScale(LINE_SCALE)) {
                    standIn.lines((x, z) -> leaf.getValue(x, z, false));
                }
            });
        }

        String readings = String.format(Locale.ROOT, "stand-in / vanilla: spread %.4f / %.4f, "
                + "zero crossings per unit %.4f / %.4f", standIn.deviation(), vanilla.deviation(),
                standIn.crossingsPerUnit(), vanilla.crossingsPerUnit());
        assertEquals(1.0, standIn.deviation() / vanilla.deviation(), TOLERANCE, readings);
        assertEquals(1.0, standIn.crossingsPerUnit() / vanilla.crossingsPerUnit(), TOLERANCE, readings);
    }

    @Test
    void theStandInFreezesAsOftenAsVanilla() {
        Random seeds = new Random(SEED);
        Shares vanilla = new Shares();
        Shares standIn = new Shares();
        for (int realization = 0; realization < REALIZATIONS; realization++) {
            Frozen frozen = Frozen.of(seeds);
            for (CuboidFace face : ATLAS.faces()) {
                addVanilla(vanilla, frozen, face);
                GenerationFoldContext.runWithFold(FOLD, () -> addStandIn(standIn, frozen, face));
            }
        }

        String readings = standIn.against(vanilla);
        assertEquals(vanilla.underIce(), standIn.underIce(), TOLERANCE, readings);
        assertEquals(vanilla.underSmall(), standIn.underSmall(), TOLERANCE, readings);
        assertEquals(vanilla.patches(), standIn.patches(), TOLERANCE, readings);
    }

    private static void addVanilla(Shares shares, Frozen frozen, CuboidFace face) {
        for (int localX = 0; localX < face.widthBlocks(); localX += GRID_STEP_BLOCKS) {
            for (int localZ = 0; localZ < face.depthBlocks(); localZ += GRID_STEP_BLOCKS) {
                double x = face.blockX(localX);
                double z = face.blockZ(localZ);
                shares.add(frozen.large().getValue(x * NoiseConstants.FROZEN_TEMPERATURE_SCALE,
                                z * NoiseConstants.FROZEN_TEMPERATURE_SCALE, false) * LARGE_VARIATION_AMPLITUDE,
                        frozen.info().getValue(x * NoiseConstants.BIOME_INFO_EDGE_SCALE,
                                z * NoiseConstants.BIOME_INFO_EDGE_SCALE, false),
                        frozen.info().getValue(x * NoiseConstants.BIOME_INFO_PATCH_SCALE,
                                z * NoiseConstants.BIOME_INFO_PATCH_SCALE, false));
            }
        }
    }

    private static void addStandIn(Shares shares, Frozen frozen, CuboidFace face) {
        for (int localX = 0; localX < face.widthBlocks(); localX += GRID_STEP_BLOCKS) {
            for (int localZ = 0; localZ < face.depthBlocks(); localZ += GRID_STEP_BLOCKS) {
                double x = face.blockX(localX);
                double z = face.blockZ(localZ);
                double large = scaled(frozen.large(), NoiseConstants.FROZEN_TEMPERATURE_SCALE, x, z);
                shares.add(large * LARGE_VARIATION_AMPLITUDE,
                        scaled(frozen.info(), NoiseConstants.BIOME_INFO_EDGE_SCALE, x, z),
                        scaled(frozen.info(), NoiseConstants.BIOME_INFO_PATCH_SCALE, x, z));
            }
        }
    }
}
