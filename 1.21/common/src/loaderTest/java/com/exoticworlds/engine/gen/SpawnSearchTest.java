package com.exoticworlds.engine.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.accessors.ShapeStamp;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.dimension.DeclaredShapes;

import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;

class SpawnSearchTest {
    private static final long SEED = 1383L;
    private static final int WIDE_CHUNKS = 1024;
    private static final SpawnPoint FAR_POINT = new SpawnPoint(300, -300);
    private static final int SEARCH_REACH_BLOCKS = 2560;
    private static final int CUBE_CHUNKS = 16;

    private static final ResourceLocation SHAPE_WITHOUT_SPAWN =
            ResourceLocation.fromNamespaceAndPath("example_mod", "shape_without_spawn");

    private static HolderLookup.Provider holders;
    private static Holder<NoiseGeneratorSettings> overworldSettings;

    @BeforeAll
    static void bootstrapVanilla() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        StartupRegistrations.options();
        holders = VanillaRegistries.createLookup();
        overworldSettings = holders.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
    }

    @Test
    void theSpawnSearchStartsAtTheSpawnPoint() {
        NoiseBasedChunkGenerator generator = noiseGenerator(FAR_POINT);
        Climate.Sampler sampler = randomState(generator, overworldSettings.value()).sampler();

        BlockPos spawn = SpawnSearch.from(generator, sampler::findSpawnPosition);

        assertTrue(Math.abs(spawn.getX() - FAR_POINT.getBlockX()) <= SEARCH_REACH_BLOCKS
                        && Math.abs(spawn.getZ() - FAR_POINT.getBlockZ()) <= SEARCH_REACH_BLOCKS,
                "spawn " + spawn + " is not near the spawn point " + FAR_POINT);
    }

    @Test
    void aWorldWithoutASpawnPointSearchesAsVanillaDoes() {
        NoiseBasedChunkGenerator generator = noiseGenerator(SpawnPoint.DEFAULT);
        Climate.Sampler sampler = randomState(generator, overworldSettings.value()).sampler();

        assertEquals(sampler.findSpawnPosition(), SpawnSearch.from(generator, sampler::findSpawnPosition));
    }

    @Test
    void aShapeWithoutTheSpawnFeatureKeepsTheVanillaSearch() {
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(
                new FixedBiomeSource(holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                overworldSettings);
        ((ShapeStamp) generator).exotic_worlds$stamp(new CarriedShape(SHAPE_WITHOUT_SPAWN,
                ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDE_CHUNKS)), ShapeOptions.DEFAULT.with(SpawnPoint.OPTION, FAR_POINT)));
        List<SpawnPoint> seen = new ArrayList<>();

        SpawnSearch.from(generator, () -> {
            seen.add(SpawnSearch.getBound());
            return ChunkPos.ZERO;
        });

        assertEquals(List.of(SpawnPoint.DEFAULT), seen);
    }

    @Test
    void aPointAtChunkZeroIsBoundAndDefaultIsNot() {
        NoiseBasedChunkGenerator atZero = noiseGenerator(new SpawnPoint(0, 0));
        NoiseBasedChunkGenerator unset = noiseGenerator(SpawnPoint.DEFAULT);
        List<SpawnPoint> seen = new ArrayList<>();

        SpawnSearch.from(atZero, () -> {
            seen.add(SpawnSearch.getBound());
            return ChunkPos.ZERO;
        });
        SpawnSearch.from(unset, () -> {
            seen.add(SpawnSearch.getBound());
            return ChunkPos.ZERO;
        });

        assertEquals(List.of(new SpawnPoint(0, 0), SpawnPoint.DEFAULT), seen);
        assertTrue(seen.get(0).isCustom(), "a chosen chunk 0, 0 is a point like any other");
    }

    @Test
    void aFlatWorldSpawnsAtItsSpawnPointChunk() {
        FlatLevelSource generator = stamped(new FlatLevelSource(
                new FlatLevelGeneratorSettings(Optional.empty(),
                        holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS), List.of())), FAR_POINT);
        Climate.Sampler sampler = randomState(noiseGenerator(SpawnPoint.DEFAULT), NoiseGeneratorSettings.dummy())
                .sampler();

        assertEquals(new ChunkPos(FAR_POINT.chunkX(), FAR_POINT.chunkZ()),
                new ChunkPos(SpawnSearch.from(generator, sampler::findSpawnPosition)));
    }

    @Test
    void theSpawnSearchOnACuboidAnswersOnAFace() {
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(
                new FixedBiomeSource(holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                overworldSettings);
        ((ShapeStamp) generator).exotic_worlds$stamp(new CarriedShape(DeclaredShapes.CUBOID,
                new CuboidShape(CUBE_CHUNKS, CUBE_CHUNKS, CUBE_CHUNKS), ShapeOptions.DEFAULT));
        WorldFold fold = GeneratorShapes.getFold(generator);
        Climate.Sampler sampler = randomState(generator, overworldSettings.value()).sampler();

        BlockPos spawn = GenerationFoldContext.withFold(fold,
                () -> SpawnSearch.overSurface(generator, sampler::findSpawnPosition));

        assertFalse(fold.isOver(new ChunkPos(spawn)), "spawn " + spawn + " is on no face");
    }

    private static NoiseBasedChunkGenerator noiseGenerator(SpawnPoint point) {
        return stamped(new NoiseBasedChunkGenerator(
                new FixedBiomeSource(holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                overworldSettings), point);
    }

    private static <G extends ChunkGenerator> G stamped(G generator, SpawnPoint point) {
        ((ShapeStamp) generator).exotic_worlds$stamp(new CarriedShape(null,
                ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDE_CHUNKS)), ShapeOptions.DEFAULT.with(SpawnPoint.OPTION, point)));
        return generator;
    }

    private static RandomState randomState(NoiseBasedChunkGenerator generator, NoiseGeneratorSettings settings) {
        return GenerationFoldContext.withRouterBuild(GeneratorShapes.getFold(generator), LevelStem.OVERWORLD, List.of(),
                () -> RandomState.create(settings, holders.lookupOrThrow(Registries.NOISE), SEED));
    }
}
