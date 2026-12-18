package com.exoticworlds.compat.wover;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

import org.betterx.wover.generator.api.biomesource.WoverBiomePicker;
import org.betterx.wover.generator.impl.map.hex.HexBiomeMap;
import org.betterx.wover.generator.impl.map.square.SquareBiomeMap;
import org.betterx.wover.util.RandomizedWeightedList;
import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.wover.RegionSize.Window;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.engine.noise.ClimateScaleCompression;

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

    private static final int HEX_WINDOW_BLOCKS = 8192;

    private static final int HEX_REGION_LINES = 32;

    private static final double[] HEX_LINE_OFFSETS = {2.0, 6.0, 10.0, 14.0, 18.0, 22.0, 26.0, 30.0};

    private static final int HEX_MAX_DISTANCE_QUARTS = 1024;

    private static final int HEX_SHARE_STEP_BLOCKS = 8;

    private static final int SQUARE_WINDOW_BLOCKS = 65536;

    private static final int SQUARE_REGION_LINES = 24;

    private static final double[] SQUARE_LINE_OFFSETS = {2.0};

    private static final int SQUARE_MAX_DISTANCE_QUARTS = 512;

    private static final int SQUARE_SHARE_STEP_BLOCKS = 64;

    private static final double REGION_TOLERANCE = 0.05;

    private static final String PALETTE_NAMESPACE = "cject";

    private static final String PALETTE_PATH = "palette_";

    private static final String SUB_BIOMES_FIELD = "subbiomes";

    private static final double SUB_BIOME_WEIGHT = 1.0;

    private static final double RARE_SUB_BIOME_WEIGHT = 0.2;

    private static final double FREQUENT_SUB_BIOME_WEIGHT = 5.0;

    private static final int SUB_BIOMES_EACH = 2;

    private static final double SUB_SHARE_TOLERANCE = 0.05;

    private static final Window HEX_WINDOW = new Window(HEX_WINDOW_BLOCKS, HEX_REGION_LINES, HEX_LINE_OFFSETS,
            HEX_MAX_DISTANCE_QUARTS, HEX_SHARE_STEP_BLOCKS);

    private static final Window SQUARE_WINDOW = new Window(SQUARE_WINDOW_BLOCKS, SQUARE_REGION_LINES,
            SQUARE_LINE_OFFSETS, SQUARE_MAX_DISTANCE_QUARTS, SQUARE_SHARE_STEP_BLOCKS);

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
        assertHexRegions(() -> new Palette(0));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithSubBiomes() {
        assertHexRegions(() -> new Palette(SUB_BIOMES_EACH));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithRareSubBiomes() {
        assertHexRegions(() -> new Palette(PALETTE, 1, RARE_SUB_BIOME_WEIGHT));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithEvenSubBiomes() {
        assertHexRegions(() -> new Palette(PALETTE, 1, SUB_BIOME_WEIGHT));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeWithFrequentSubBiomes() {
        assertHexRegions(() -> new Palette(PALETTE, 1, FREQUENT_SUB_BIOME_WEIGHT));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeOnEightBiomes() {
        assertHexRegions(() -> new Palette(EIGHT_BIOMES, 0));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeOnFourBiomes() {
        assertHexRegions(() -> new Palette(FOUR_BIOMES, 0));
    }

    @Test
    void theHexLapMapKeepsWorldWeaversRegionSizeOnThreeBiomes() {
        assertHexRegions(() -> new Palette(THREE_BIOMES, 0));
    }

    @Test
    void theSquareLapMapKeepsWorldWeaversRegionSizeOnFourBiomes() {
        assertSquareRegions(() -> new Palette(FOUR_BIOMES, 0));
    }

    @Test
    void theSquareLapMapKeepsWorldWeaversRegionSizeOnThreeBiomes() {
        assertSquareRegions(() -> new Palette(THREE_BIOMES, 0));
    }

    @Test
    void theSquareLapMapKeepsWorldWeaversRegionSize() {
        assertSquareRegions(() -> new Palette(0));
    }

    @Test
    void theSquareLapMapKeepsWorldWeaversRegionSizeWithSubBiomes() {
        assertSquareRegions(() -> new Palette(SUB_BIOMES_EACH));
    }

    private static void assertHexRegions(Supplier<Palette> palettes) {
        Palette own = palettes.get();
        Palette lap = palettes.get();
        HexBiomeMap reference = new HexBiomeMap(SEED, BIOME_SIZE, own);
        HexLapMap<WoverBiomePicker.PickableBiome> folded = new HexLapMap<>(WorldFolds.NOOP, HEX_SCALE,
                ClimateScaleCompression.NO_COMPRESSION, SEED, lap.toLapPicker());
        assertRegionsMatch(
                new RegionSize.Sample((x, z) -> reference.getBiome(x, 0.0, z), own.subBiomes::contains),
                new RegionSize.Sample(folded::biomeAt, lap.subBiomes::contains), HEX_WINDOW);
    }

    private static void assertSquareRegions(Supplier<Palette> palettes) {
        Palette own = palettes.get();
        Palette lap = palettes.get();
        SquareBiomeMap reference = new SquareBiomeMap(SEED, BIOME_SIZE, own);
        SquareLapMap<WoverBiomePicker.PickableBiome> folded = new SquareLapMap<>(WorldFolds.NOOP, BIOME_SIZE,
                ClimateScaleCompression.NO_COMPRESSION, SEED, lap.toLapPicker());
        assertRegionsMatch(
                new RegionSize.Sample((x, z) -> reference.getBiome(x, 0.0, z), own.subBiomes::contains),
                new RegionSize.Sample(folded::biomeAt, lap.subBiomes::contains), SQUARE_WINDOW);
    }

    private static void assertRegionsMatch(RegionSize.Sample reference, RegionSize.Sample folded, Window window) {
        List<RegionSize> sizes = List.of(reference, folded).parallelStream().map(map -> map.measure(window)).toList();
        RegionSize own = sizes.getFirst();
        RegionSize lap = sizes.getLast();
        String readings = String.format(Locale.ROOT, "WorldWeaver's own map: %s, sub-biomes %.3f, the lap map: %s, "
                + "sub-biomes %.3f", own, own.subShare(), lap, lap.subShare());
        assertEquals(1.0, lap.halfDistance() / own.halfDistance(), REGION_TOLERANCE, readings);
        assertEquals(own.subShare(), lap.subShare(), SUB_SHARE_TOLERANCE, readings);
    }
}
