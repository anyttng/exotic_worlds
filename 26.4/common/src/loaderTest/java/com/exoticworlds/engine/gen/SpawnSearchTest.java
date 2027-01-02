package com.exoticworlds.engine.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.dimension.DeclaredShapes;
import com.exoticworlds.accessors.ShapeStamp;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.StartupRegistrations;

import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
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

    private static final Identifier SHAPE_WITHOUT_SPAWN =
            Identifier.fromNamespaceAndPath("example_mod", "shape_without_spawn");

    private static HolderLookup.Provider holders;
    private static Holder<NoiseGeneratorSettings> overworldSettings;

    @BeforeAll
    static void bootstrapVanilla() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        StartupRegistrations.options();
        holders = VanillaRegistries.createWorldLookup();
        overworldSettings = holders.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
    }

    @Test
    void theSpawnSearchStartsAtTheSpawnPoint() {
        NoiseBasedChunkGenerator generator = noiseGenerator(FAR_POINT);
        RandomState state = randomState(generator);

        ChunkPos spawn = SpawnSearch.from(generator, () -> generator.getOrigin(state));

        assertTrue(Math.abs(spawn.getMinBlockX() - FAR_POINT.getBlockX()) <= SEARCH_REACH_BLOCKS
                        && Math.abs(spawn.getMinBlockZ() - FAR_POINT.getBlockZ()) <= SEARCH_REACH_BLOCKS,
                "spawn chunk " + spawn + " is not near the spawn point " + FAR_POINT);
    }

    @Test
    void theStructureOriginKeepsSearchingFromZero() {
        NoiseBasedChunkGenerator moved = noiseGenerator(FAR_POINT);
        NoiseBasedChunkGenerator unmoved = noiseGenerator(SpawnPoint.DEFAULT);
        RandomState state = randomState(unmoved);

        assertEquals(unmoved.getOrigin(state), moved.getOrigin(state));
    }

    @Test
    void aWorldWithoutASpawnPointSearchesAsVanillaDoes() {
        NoiseBasedChunkGenerator generator = noiseGenerator(SpawnPoint.DEFAULT);
        RandomState state = randomState(generator);

        assertEquals(generator.getOrigin(state), SpawnSearch.from(generator, () -> generator.getOrigin(state)));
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
        RandomState state = randomState(noiseGenerator(SpawnPoint.DEFAULT));

        assertEquals(new ChunkPos(FAR_POINT.chunkX(), FAR_POINT.chunkZ()),
                SpawnSearch.from(generator, () -> generator.getOrigin(state)));
    }

    @Test
    void theSpawnSearchOnACuboidAnswersOnAFace() {
        NoiseBasedChunkGenerator generator = stamped(new NoiseBasedChunkGenerator(
                new FixedBiomeSource(holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                overworldSettings), new CarriedShape(DeclaredShapes.CUBOID,
                        new CuboidShape(CUBE_CHUNKS, CUBE_CHUNKS, CUBE_CHUNKS), ShapeOptions.DEFAULT));
        RandomState state = randomState(generator);

        ChunkPos origin = generator.getOrigin(state);

        assertFalse(GeneratorShapes.getFold(generator).isOver(origin), "origin " + origin + " is on no face");
    }

    private static NoiseBasedChunkGenerator noiseGenerator(SpawnPoint point) {
        return stamped(new NoiseBasedChunkGenerator(
                new FixedBiomeSource(holders.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                overworldSettings), point);
    }

    private static <G extends ChunkGenerator> G stamped(G generator, SpawnPoint point) {
        return stamped(generator, new CarriedShape(null,
                ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDE_CHUNKS)), ShapeOptions.DEFAULT.with(SpawnPoint.OPTION, point)));
    }

    private static <G extends ChunkGenerator> G stamped(G generator, CarriedShape shape) {
        ((ShapeStamp) generator).exotic_worlds$stamp(shape);
        return generator;
    }

    private static RandomState randomState(NoiseBasedChunkGenerator generator) {
        return GenerationFoldContext.withRouterBuild(GeneratorShapes.getFold(generator), LevelStem.OVERWORLD,
                List.of(),
                () -> RandomState.createForTesting(holders.lookupOrThrow(Registries.NOISE), SEED, overworldSettings.value()));
    }
}
