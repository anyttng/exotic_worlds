package com.exoticworlds.engine.noise;

import java.util.List;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.feature.GenerationFeature;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.feature.compactbiomes.ClimateScale;
import com.exoticworlds.shape.feature.compactbiomes.CompactBiomes;
import com.exoticworlds.shape.feature.guaranteedland.GuaranteedLand;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;

import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public final class ClimateScanFixture {
    public static final int SCAN_Y_BLOCKS = 64;

    public static final long SEED_BASE = 0x5EED5EED5L;

    public record WorldType(String name, ResourceKey<NoiseGeneratorSettings> settings,
            ResourceKey<MultiNoiseBiomeSourceParameterList> biomes, boolean nether, boolean gated) {
    }

    public static final List<WorldType> TYPES = List.of(
            new WorldType("default", NoiseGeneratorSettings.OVERWORLD,
                    MultiNoiseBiomeSourceParameterLists.OVERWORLD, false, true),
            new WorldType("large biomes", NoiseGeneratorSettings.LARGE_BIOMES,
                    MultiNoiseBiomeSourceParameterLists.OVERWORLD, false, true),
            new WorldType("amplified", NoiseGeneratorSettings.AMPLIFIED,
                    MultiNoiseBiomeSourceParameterLists.OVERWORLD, false, true),
            new WorldType("nether", NoiseGeneratorSettings.NETHER,
                    MultiNoiseBiomeSourceParameterLists.NETHER, true, false));

    private static HolderLookup.Provider holders;
    private static HolderGetter<NormalNoise> noises;

    public static void bootstrapVanilla() {
        if (holders != null) {
            return;
        }

        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        StartupRegistrations.options();
        holders = VanillaRegistries.createWorldLookup();
        noises = holders.lookupOrThrow(Registries.NOISE);
    }

    public static MultiNoiseBiomeSource biomeSource(WorldType type) {
        Holder<MultiNoiseBiomeSourceParameterList> preset = holders
                .lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(type.biomes());
        return MultiNoiseBiomeSource.createFromPreset(preset);
    }

    public static PeriodicFold torusOfWidth(int widthBlocks) {
        return PeriodicFolds.of(
                ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthBlocks / 16)));
    }

    public static PeriodicFold strongTorusOfWidth(int widthBlocks) {
        return PeriodicFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthBlocks / 16)),
                ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), ClimateScale.STRONG));
    }

    public static PeriodicFold guaranteedTorusOfWidth(int widthBlocks) {
        return PeriodicFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthBlocks / 16)),
                ShapeOptions.DEFAULT.with(GuaranteedLand.FEATURE.getOption(), true));
    }

    public static PeriodicFold uncompressedTorusOfWidth(int widthBlocks) {
        return PeriodicFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthBlocks / 16)),
                ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), ClimateScale.OFF));
    }

    public static PeriodicFold cylinderOfWidth(int widthBlocks) {
        return PeriodicFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, widthBlocks / 16)));
    }

    public static PeriodicFold uncompressedCylinderOfWidth(int widthBlocks) {
        return PeriodicFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, widthBlocks / 16)),
                ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), ClimateScale.OFF));
    }

    public static NormalNoise noiseParameters(ResourceKey<NormalNoise> key) {
        return noises.getOrThrow(key).value();
    }

    public static Holder<Biome> biome(ResourceKey<Biome> key) {
        return holders.lookupOrThrow(Registries.BIOME).getOrThrow(key);
    }

    public static DensityFunction densityFunction(ResourceKey<DensityFunction> key) {
        return holders.lookupOrThrow(Registries.DENSITY_FUNCTION).getOrThrow(key).value();
    }

    public static NoiseGeneratorSettings settingsOf(WorldType type) {
        return settingsOf(type.settings());
    }

    public static NoiseGeneratorSettings settingsOf(ResourceKey<NoiseGeneratorSettings> key) {
        return holders.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key).value();
    }

    public static RandomState randomState(WorldType type, WorldFold fold, long seed) {
        return randomState(settingsOf(type), fold, seed);
    }

    public static RandomState randomState(NoiseGeneratorSettings settings, WorldFold fold, long seed) {
        return randomState(settings, fold, seed,
                List.copyOf(StartupRegistrations.noiseFeaturesFor(fold.getOptions())));
    }

    public static RandomState randomState(NoiseGeneratorSettings settings, WorldFold fold, long seed,
            List<GenerationFeature> features) {
        return randomState(settings, fold, seed, LevelStem.OVERWORLD, features);
    }

    public static RandomState randomState(NoiseGeneratorSettings settings, WorldFold fold, long seed,
            ResourceKey<LevelStem> dimension, List<GenerationFeature> features) {
        return GenerationFoldContext.withRouterBuild(fold.isWrapped() ? fold : null, dimension, features,
                () -> RandomState.createForTesting(noises, seed, settings));
    }

    private ClimateScanFixture() {
    }
}
