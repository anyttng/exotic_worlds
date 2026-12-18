package com.exoticworlds.compat.wover;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import org.betterx.wover.generator.api.biomesource.WoverBiomePicker;
import org.betterx.wover.generator.api.map.BiomeMap;
import org.betterx.wover.generator.impl.map.hex.HexBiomeMap;
import org.betterx.wover.generator.impl.map.square.SquareBiomeMap;
import org.betterx.wover.util.RandomizedWeightedList;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.engine.noise.ClimateScaleCompression;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.WorldgenRandom;

class WorldWeaverRegionsTest {
    private static final int BIOME_SIZE = 256;

    private static final float HEX_SCALE = BIOME_SIZE / 8.0F;

    private static final int SEED = 0x900;

    private static final int PALETTE = 16;

    private static final int EIGHT_BIOMES = 8;

    private static final int FOUR_BIOMES = 4;

    private static final int THREE_BIOMES = 3;

    private static final int WINDOW_BLOCKS = 8192;

    private static final int QUART = 4;

    private static final int REGION_LINES = 32;

    private static final double[] LINE_OFFSETS = {2.0, 6.0, 10.0, 14.0, 18.0, 22.0, 26.0, 30.0};

    private static final double HALF_SAME = 0.5;

    private static final double REGION_TOLERANCE = 0.05;

    private static final String PALETTE_NAMESPACE = "cject";

    private static final String PALETTE_PATH = "palette_";

    private static final String SUB_BIOMES_FIELD = "subbiomes";

    private static final double SUB_BIOME_WEIGHT = 1.0;

    private static final double RARE_SUB_BIOME_WEIGHT = 0.2;

    private static final double FREQUENT_SUB_BIOME_WEIGHT = 5.0;

    private static final int SUB_BIOMES_EACH = 2;

    private static final double SUB_SHARE_TOLERANCE = 0.05;

    private static final int SHARE_STEP_BLOCKS = 8;

    private interface Cells {
        Object at(double x, double z);
    }

    private record Regions(double halfDistance) {
        static Regions of(Cells cells) {
            int windowQuarts = WINDOW_BLOCKS / QUART;
            int maxDistance = windowQuarts / 2;
            long[] same = new long[maxDistance + 1];
            long[] compared = new long[maxDistance + 1];
            for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                for (double offset : LINE_OFFSETS) {
                    for (int line = 0; line < REGION_LINES; line++) {
                        double cross = -WINDOW_BLOCKS / 2.0 + (double) line * WINDOW_BLOCKS / REGION_LINES + offset;
                        Object[] picks = new Object[windowQuarts + maxDistance];
                        for (int quart = 0; quart < picks.length; quart++) {
                            double along = -WINDOW_BLOCKS / 2.0 + (double) quart * QUART;
                            picks[quart] = axis == Direction.Axis.X ? cells.at(along, cross) : cells.at(cross, along);
                        }

                        for (int start = 0; start < windowQuarts; start++) {
                            for (int distance = 1; distance <= maxDistance; distance++) {
                                compared[distance]++;
                                if (picks[start].equals(picks[start + distance])) {
                                    same[distance]++;
                                }
                            }
                        }
                    }
                }
            }

            return new Regions(halfDistance(same, compared));
        }

        private static double halfDistance(long[] same, long[] compared) {
            double before = 1.0;
            for (int distance = 1; distance < same.length; distance++) {
                double share = (double) same[distance] / compared[distance];
                if (share <= HALF_SAME) {
                    return distance - 1 + (before - HALF_SAME) / (before - share);
                }

                before = share;
            }

            return Double.NaN;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "half at %.2f quarts", this.halfDistance);
        }
    }

    private static final class Palette extends WoverBiomePicker {
        private final PickableBiome[] biomes;

        private final Set<PickableBiome> subBiomes = new HashSet<>();

        Palette(int subBiomesEach) {
            this(PALETTE, subBiomesEach);
        }

        Palette(int biomeCount, int subBiomesEach) {
            this(biomeCount, subBiomesEach, SUB_BIOME_WEIGHT);
        }

        Palette(int biomeCount, int subBiomesEach, double subBiomeWeight) {
            super((HolderGetter<Biome>) null, key(0));
            this.biomes = new PickableBiome[biomeCount];
            for (int index = 0; index < biomeCount; index++) {
                this.biomes[index] = new WoverBiomePicker((HolderGetter<Biome>) null, key(index)).fallbackBiome;
                for (int sub = 0; sub < subBiomesEach; sub++) {
                    PickableBiome subBiome = new WoverBiomePicker((HolderGetter<Biome>) null,
                            key(biomeCount + index * subBiomesEach + sub)).fallbackBiome;
                    this.subBiomes.add(subBiome);
                    addSubBiome(this.biomes[index], subBiome, subBiomeWeight);
                }
            }
        }

        @SuppressWarnings("unchecked")
        private static void addSubBiome(PickableBiome parent, PickableBiome sub, double weight) {
            try {
                Field subBiomes = PickableBiome.class.getDeclaredField(SUB_BIOMES_FIELD);
                subBiomes.setAccessible(true);
                ((RandomizedWeightedList<PickableBiome>) subBiomes.get(parent)).add(sub, weight);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public PickableBiome getBiome(WorldgenRandom random) {
            return this.biomes[random.nextInt(this.biomes.length)];
        }

        double subShare(Cells cells) {
            long subs = 0;
            long samples = 0;
            for (int x = -WINDOW_BLOCKS / 2; x < WINDOW_BLOCKS / 2; x += SHARE_STEP_BLOCKS) {
                for (int z = -WINDOW_BLOCKS / 2; z < WINDOW_BLOCKS / 2; z += SHARE_STEP_BLOCKS) {
                    samples++;
                    subs += this.subBiomes.contains(cells.at(x, z)) ? 1 : 0;
                }
            }

            return (double) subs / samples;
        }

        LapPicker<PickableBiome> toLapPicker() {
            return new LapPicker<>(this::getBiome, PickableBiome::getSubBiome);
        }

        private static ResourceKey<Biome> key(int index) {
            return ResourceKey.create(Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(PALETTE_NAMESPACE, PALETTE_PATH + index));
        }
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSize() {
        assertHexRegions(new Palette(0));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithSubBiomes() {
        assertHexRegions(new Palette(SUB_BIOMES_EACH));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithRareSubBiomes() {
        assertHexRegions(new Palette(PALETTE, 1, RARE_SUB_BIOME_WEIGHT));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithEvenSubBiomes() {
        assertHexRegions(new Palette(PALETTE, 1, SUB_BIOME_WEIGHT));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithFrequentSubBiomes() {
        assertHexRegions(new Palette(PALETTE, 1, FREQUENT_SUB_BIOME_WEIGHT));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeOnEightBiomes() {
        assertHexRegions(new Palette(EIGHT_BIOMES, 0));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeOnFourBiomes() {
        assertHexRegions(new Palette(FOUR_BIOMES, 0));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeOnThreeBiomes() {
        assertHexRegions(new Palette(THREE_BIOMES, 0));
    }

    @Test
    void theSquareLapMapKeepsWorldWeaversRegionSize() {
        assertSquareRegions(new Palette(0));
    }

    @Test
    void theSquareLapMapKeepsWorldWeaversRegionSizeWithSubBiomes() {
        assertSquareRegions(new Palette(SUB_BIOMES_EACH));
    }

    private static void assertHexRegions(Palette palette) {
        HexLapMap<WoverBiomePicker.PickableBiome> lap = new HexLapMap<>(WorldFolds.NOOP, HEX_SCALE,
                ClimateScaleCompression.NO_COMPRESSION, SEED, palette.toLapPicker());
        assertRegionsMatch(new HexBiomeMap(SEED, BIOME_SIZE, palette), lap, palette);
    }

    private static void assertSquareRegions(Palette palette) {
        SquareLapMap<WoverBiomePicker.PickableBiome> lap = new SquareLapMap<>(WorldFolds.NOOP, BIOME_SIZE,
                ClimateScaleCompression.NO_COMPRESSION, SEED, palette.toLapPicker());
        assertRegionsMatch(new SquareBiomeMap(SEED, BIOME_SIZE, palette), lap, palette);
    }

    private static void assertRegionsMatch(BiomeMap own, LapMap<WoverBiomePicker.PickableBiome> lap,
            Palette palette) {
        Cells ownCells = (x, z) -> own.getBiome(x, 0.0, z);
        Cells lapCells = lap::biomeAt;
        Regions ownRegions = Regions.of(ownCells);
        Regions lapRegions = Regions.of(lapCells);
        double ownSubShare = palette.subShare(ownCells);
        double lapSubShare = palette.subShare(lapCells);
        String readings = String.format(Locale.ROOT, "WorldWeaver's own map: %s, sub-biomes %.3f; the lap map: %s, "
                + "sub-biomes %.3f", ownRegions, ownSubShare, lapRegions, lapSubShare);
        assertEquals(1.0, lapRegions.halfDistance() / ownRegions.halfDistance(), REGION_TOLERANCE, readings);
        assertEquals(ownSubShare, lapSubShare, SUB_SHARE_TOLERANCE, readings);
    }
}
