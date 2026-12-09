package com.exoticworlds.engine.noise.check;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.mixin.ChunkGeneratorAccessor;
import com.exoticworlds.mixin.NoiseBasedChunkGeneratorAccessor;
import com.exoticworlds.mixin.StructureManagerAccessor;
import com.mojang.logging.LogUtils;

import net.minecraft.CrashReport;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.CachedChunkBiomeResolver;
import net.minecraft.world.level.biome.NoiseBiomeChunk;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;

final class LapTwinChunks {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String DESCRIPTION_PREFIX = "Description: ";
    private static final String NOT_REPORTED = "none";
    private static final Set<Heightmap.Types> PRIMED_HEIGHTMAPS = EnumSet.of(Heightmap.Types.MOTION_BLOCKING,
            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE);
    private static final ChunkStatus FEATURES_INPUT_STATUS = ChunkStatus.FEATURES.getParent();

    record Inputs(ServerLevel level, NoiseBasedChunkGenerator generator, RandomState randomState,
            BiomeManager biomeManager, WorldFold fold, SeamCauseSearch.Lap lap) {
    }

    record Reading(boolean isRead, List<SeamVerdict.Break> breaks) {
        private static final Reading UNREAD = new Reading(false, List.of());
    }

    private static final class Twin implements AutoCloseable {
        private final Inputs inputs;
        private final ProtoChunk chunk;
        private final NoiseChunk noise;

        private Twin(Inputs inputs, ChunkPos pos) {
            this.inputs = inputs;
            this.chunk = biomesOnly(inputs, pos);
            NoiseGeneratorSettings settings = inputs.generator().generatorSettings().value();
            NoiseSettings noiseSettings = settings.noiseSettings()
                    .clampToHeightAccessor(this.chunk.getHeightAccessorForGeneration());
            this.noise = new NoiseChunk(inputs.randomState(), null, settings,
                    steps(inputs).exotic_worlds$getGlobalFluidPicker().get(), Blender.empty(),
                    NoiseBasedChunkGeneratorAccessor.exotic_worlds$chunkVolume(this.chunk, noiseSettings));
            steps(inputs).exotic_worlds$doFill(this.noise, this.chunk);
        }

        private void surface(MaterialRule rule) {
            steps(this.inputs).exotic_worlds$buildSurface(this.chunk, this.noise, this.inputs.randomState(),
                    this.inputs.biomeManager(), null, rule);
        }

        private CarverRecording carvers(MaterialRule rule) {
            CarverRecording recording = new CarverRecording();
            CarverRecording.recording(recording, () -> {
                steps(this.inputs).exotic_worlds$generateCarvers(this.chunk, Blender.empty(), this.noise,
                        this.inputs.randomState(), this.inputs.biomeManager(), null, rule);
                return recording;
            });
            return recording;
        }

        private FeatureRecording features(ProtoChunk[] grid) {
            for (ProtoChunk gridChunk : grid) {
                gridChunk.setPersistedStatus(FEATURES_INPUT_STATUS);
            }

            Heightmap.primeHeightmaps(this.chunk, PRIMED_HEIGHTMAPS);
            FeatureRecording recording = new FeatureRecording(this.chunk);
            ServerLevel level = this.inputs.level();
            LapTwinRegion region = new LapTwinRegion(level, this.inputs.randomState(),
                    this.inputs.fold().fold(this.chunk.getPos()), grid, recording);
            StructureManager structures = new StructureManager(region, new WorldOptions(level.getSeed(), false, false),
                    ((StructureManagerAccessor) level.structureManager()).exotic_worlds$getStructureCheck());
            FeatureRecording.recording(recording, () -> {
                this.inputs.generator().applyBiomeDecoration(region, this.chunk, structures);
                return recording;
            });
            return recording;
        }

        @Override
        public void close() {
            this.noise.close();
        }
    }

    static Reading read(Inputs inputs, ChunkPos here) {
        try {
            return GenerationFoldContext.withFold(inputs.fold(), () -> readFolded(inputs, here));
        } catch (RuntimeException unread) {
            CrashReport report = unread instanceof ReportedException reported ? reported.getReport() : null;
            Throwable cause = report != null ? report.getException() : unread;
            LOGGER.warn("[ew/world-loop] twins_unread level={} chunk_x={} chunk_z={} text={} feature={} cause={} at={}",
                    inputs.level().dimension().identifier(), here.x(), here.z(), unread.toString(),
                    report != null ? descriptionOf(report) : NOT_REPORTED, cause.toString(), firstFrameOf(cause));
            return Reading.UNREAD;
        }
    }

    private static String descriptionOf(CrashReport report) {
        return report.getDetails().lines()
                .map(String::strip)
                .filter(line -> line.startsWith(DESCRIPTION_PREFIX))
                .map(line -> line.substring(DESCRIPTION_PREFIX.length()))
                .findFirst()
                .orElse(NOT_REPORTED);
    }

    private static String firstFrameOf(Throwable cause) {
        StackTraceElement[] frames = cause.getStackTrace();
        return frames.length > 0 ? frames[0].toString() : NOT_REPORTED;
    }

    private static Reading readFolded(Inputs inputs, ChunkPos herePos) {
        ChunkPos therePos = lapAway(inputs.lap(), herePos);
        MaterialRule rule = inputs.generator().generatorSettings().value().materialRule().value();
        List<SeamVerdict.Break> breaks = new ArrayList<>();
        SeamCauseSearch.Point surfaceAt = null;
        try (Twin here = new Twin(inputs, herePos); Twin there = new Twin(inputs, therePos)) {
            if (!areBiomesEqual(here.chunk, there.chunk) || differenceOf(here.chunk, there.chunk) != null) {
                return Reading.UNREAD;
            }

            here.surface(rule);
            there.surface(rule);
            surfaceAt = differenceOf(here.chunk, there.chunk);
            SeamCause carvers = CarverCauseSearch.causeOf(here.carvers(rule).getCarved(), there.carvers(rule).getCarved(),
                    inputs.level().registryAccess().lookupOrThrow(Registries.CARVER));
            if (carvers != null) {
                breaks.add(new SeamVerdict.Break(SeamField.CARVERS.getId(), carvers));
            } else if (surfaceAt == null) {
                SeamCause features = featuresCause(inputs, here, there);
                if (features != null) {
                    breaks.add(new SeamVerdict.Break(SeamField.FEATURES.getId(), features));
                }
            }
        }

        if (surfaceAt != null) {
            breaks.addFirst(new SeamVerdict.Break(SeamField.SURFACE.getId(), surfaceCause(inputs, herePos, rule,
                    surfaceAt)));
        }

        return new Reading(true, breaks);
    }

    private static @Nullable SeamCause featuresCause(Inputs inputs, Twin here, Twin there) {
        SeamCauseSearch.Point carvedAt = differenceOf(here.chunk, there.chunk);
        if (carvedAt != null) {
            LOGGER.warn("[ew/world-loop] features_unread level={} chunk_x={} chunk_z={} reason=carved_blocks x={} y={} z={}",
                    inputs.level().dimension().identifier(), here.chunk.getPos().x(), here.chunk.getPos().z(),
                    carvedAt.x(), carvedAt.y(), carvedAt.z());
            return null;
        }

        ProtoChunk[] hereGrid = gridAround(inputs, here.chunk);
        ProtoChunk[] thereGrid = gridAround(inputs, there.chunk);
        for (int index = 0; index < hereGrid.length; index++) {
            if (!areBiomesEqual(hereGrid[index], thereGrid[index])) {
                LOGGER.warn("[ew/world-loop] features_unread level={} chunk_x={} chunk_z={} reason=neighbor_biomes",
                        inputs.level().dimension().identifier(), here.chunk.getPos().x(), here.chunk.getPos().z());
                return null;
            }
        }

        RegistryAccess registries = inputs.level().registryAccess();
        return FeatureCauseSearch.causeOf(here.features(hereGrid), there.features(thereGrid),
                new FeatureCauseSearch.Lookups(registries.lookupOrThrow(Registries.PLACED_FEATURE),
                        registries.lookupOrThrow(Registries.FEATURE)));
    }

    private static ProtoChunk[] gridAround(Inputs inputs, ProtoChunk center) {
        ProtoChunk[] grid = new ProtoChunk[LapTwinGrid.SIDE_CHUNKS * LapTwinGrid.SIDE_CHUNKS];
        ChunkPos centerPos = center.getPos();
        for (int offsetZ = -LapTwinGrid.REACH_CHUNKS; offsetZ <= LapTwinGrid.REACH_CHUNKS; offsetZ++) {
            for (int offsetX = -LapTwinGrid.REACH_CHUNKS; offsetX <= LapTwinGrid.REACH_CHUNKS; offsetX++) {
                grid[LapTwinGrid.indexOf(offsetX, offsetZ)] =
                        offsetX == 0 && offsetZ == 0
                                ? center
                                : biomesOnly(inputs, new ChunkPos(centerPos.x() + offsetX, centerPos.z() + offsetZ));
            }
        }

        return grid;
    }

    private static ProtoChunk biomesOnly(Inputs inputs, ChunkPos pos) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, inputs.level(),
                inputs.level().palettedContainerFactory(), null);
        ((ChunkGeneratorAccessor) inputs.generator()).exotic_worlds$doCreateNoiseBiomes(Blender.empty(),
                inputs.randomState(), chunk, inputs.level().palettedContainerFactory());
        chunk.fillBiomes(new CachedChunkBiomeResolver(chunk, noiseBiomesAround(inputs, chunk),
                BiomeManager.obfuscateSeed(inputs.randomState().seed())));
        chunk.setPersistedStatus(ChunkStatus.BIOMES);
        return chunk;
    }

    private static NoiseBiomeResolver noiseBiomesAround(Inputs inputs, ProtoChunk chunk) {
        NoiseBiomeChunk own = Objects.requireNonNull(chunk.getNoiseBiomeChunk());
        ChunkPos pos = chunk.getPos();
        return (quartX, quartY, quartZ) ->
                QuartPos.toSection(quartX) == pos.x() && QuartPos.toSection(quartZ) == pos.z()
                        ? own.getNoiseBiome(quartX, quartY, quartZ)
                        : inputs.biomeManager().getNoiseBiome(quartX, quartY, quartZ);
    }

    private static SeamCause surfaceCause(Inputs inputs, ChunkPos herePos, MaterialRule rule,
            SeamCauseSearch.Point at) {
        MaterialCauseSearch.Recorder hereRecorder = new MaterialCauseSearch.Recorder(rule, at);
        MaterialCauseSearch.Recorder thereRecorder = new MaterialCauseSearch.Recorder(rule, inputs.lap().away(at));
        try (Twin here = new Twin(inputs, herePos); Twin there = new Twin(inputs, lapAway(inputs.lap(), herePos))) {
            here.surface(hereRecorder);
            there.surface(thereRecorder);
        }

        return MaterialCauseSearch.causeOf(rule, hereRecorder.getAnswers(), thereRecorder.getAnswers());
    }

    private static SeamCauseSearch.@Nullable Point differenceOf(ProtoChunk here, ProtoChunk there) {
        BlockPos.MutableBlockPos herePos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos therePos = new BlockPos.MutableBlockPos();
        int hereX = here.getPos().getMinBlockX();
        int hereZ = here.getPos().getMinBlockZ();
        int thereX = there.getPos().getMinBlockX();
        int thereZ = there.getPos().getMinBlockZ();
        for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int y = here.getMaxY(); y >= here.getMinY(); y--) {
                    BlockState hereState = here.getBlockState(herePos.set(hereX + x, y, hereZ + z));
                    BlockState thereState = there.getBlockState(therePos.set(thereX + x, y, thereZ + z));
                    if (hereState != thereState) {
                        return new SeamCauseSearch.Point(hereX + x, y, hereZ + z);
                    }
                }
            }
        }

        return null;
    }

    private static boolean areBiomesEqual(ChunkAccess here, ChunkAccess there) {
        int hereX = here.getPos().getMinBlockX();
        int hereZ = here.getPos().getMinBlockZ();
        int thereX = there.getPos().getMinBlockX();
        int thereZ = there.getPos().getMinBlockZ();
        for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int y = here.getMinY(); y <= here.getMaxY(); y++) {
                    if (!here.getBiome(hereX + x, y, hereZ + z).equals(there.getBiome(thereX + x, y, thereZ + z))) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private static ChunkPos lapAway(SeamCauseSearch.Lap lap, ChunkPos pos) {
        SeamCauseSearch.Point away = lap.away(new SeamCauseSearch.Point(pos.getMinBlockX(), 0, pos.getMinBlockZ()));
        return ChunkPos.containing(new BlockPos(away.x(), away.y(), away.z()));
    }

    private static NoiseBasedChunkGeneratorAccessor steps(Inputs inputs) {
        return (NoiseBasedChunkGeneratorAccessor) inputs.generator();
    }

    private LapTwinChunks() {
    }
}
