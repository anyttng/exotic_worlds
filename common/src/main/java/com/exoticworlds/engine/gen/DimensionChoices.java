package com.exoticworlds.engine.gen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.ShapeStamp;
import com.exoticworlds.core.gen.StructureSection;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.world.shape.DimensionTable;
import com.exoticworlds.core.gen.EndTerrain;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.registry.RegistryReads;
import com.exoticworlds.core.registry.ResourceKeys;
import com.exoticworlds.engine.gen.structure.StructureOffers;
import com.exoticworlds.engine.level.LevelRebuild;
import com.exoticworlds.engine.net.DimensionChoicesPayload;
import com.exoticworlds.engine.net.WorldShapeSync;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.LevelResource;

public final class DimensionChoices {
    private static final String REGION_FOLDER = "region";
    private static final String REGION_SUFFIX = ".mca";
    private static final double NO_COORDINATE_SCALE = 0.0;
    private static final List<ResourceKey<LevelStem>> VANILLA_ORDER =
            List.of(LevelStem.OVERWORLD, LevelStem.NETHER, LevelStem.END);
    private static final Comparator<ResourceKey<LevelStem>> STEM_ORDER = Comparator
            .comparingInt(DimensionChoices::vanillaIndex)
            .thenComparing(ResourceKeys::toIdText);

    public enum Refusal {
        VANILLA,
        UNKNOWN,
        DECIDED,
        GENERATED
    }

    public static List<DimensionChoicesPayload.Row> rows(MinecraftServer server) {
        DimensionTable table = getStoredTable(server);
        return stems(server).map(key -> {
            Refusal refusal = refusalOf(server, key);
            DimensionTable.Entry entry = table.getEntry(key);
            return new DimensionChoicesPayload.Row(key, Optional.ofNullable(refusal),
                    entry != null ? entry : refusal == null ? DimensionTable.Entry.FROM_OVERWORLD : getLiveEntry(server, key),
                    coordinateScale(server, key), isEndTerrain(server, key),
                    refusal == null ? getStructures(server, key) : List.of());
        }).toList();
    }

    public static List<ResourceKey<LevelStem>> undecided(MinecraftServer server) {
        if (!isShaped(server)) {
            return List.of();
        }

        return stems(server).filter(key -> refusalOf(server, key) == null).toList();
    }

    public static @Nullable Refusal choose(MinecraftServer server, ResourceKey<LevelStem> key,
            DimensionTable.Entry entry) {
        Refusal refusal = refusalOf(server, key);
        if (refusal != null) {
            return refusal;
        }

        writeTable(server, table -> table.with(key, entry));
        applyLive(server, key);
        return null;
    }

    public static void recordFirstStart(MinecraftServer server) {
        if (server.getWorldData().overworldData().isInitialized() || !isShaped(server)) {
            return;
        }

        DimensionTable table = getStoredTable(server);
        List<ResourceKey<LevelStem>> present = stems(server)
                .filter(key -> !DimensionTable.isVanillaStem(key) && table.getEntry(key) == null)
                .toList();
        if (present.isEmpty()) {
            return;
        }

        writeTable(server, current -> {
            DimensionTable recorded = current;
            for (ResourceKey<LevelStem> key : present) {
                recorded = recorded.with(key, DimensionTable.Entry.FROM_OVERWORLD);
            }

            return recorded;
        });
    }

    private static void applyLive(MinecraftServer server, ResourceKey<LevelStem> key) {
        ServerLevel level = Objects.requireNonNull(server.getLevel(Registries.levelStemToLevel(key)),
                "A choice is accepted only for a live level");
        ShapedDimensions.rederive(getLiveStems(server), key);
        WorldShapeSync.sendToAll(LevelRebuild.rebuild(server, level));
    }

    private static @Nullable Refusal refusalOf(MinecraftServer server, ResourceKey<LevelStem> key) {
        if (DimensionTable.isVanillaStem(key)) {
            return Refusal.VANILLA;
        }

        ServerLevel level = server.getLevel(Registries.levelStemToLevel(key));
        if (level == null) {
            return Refusal.UNKNOWN;
        }

        if (getStoredTable(server).getEntry(key) != null) {
            return Refusal.DECIDED;
        }

        return level.getChunkSource().getLoadedChunksCount() > 0 || hasRegionFiles(server, level.dimension())
                ? Refusal.GENERATED
                : null;
    }

    private static boolean hasRegionFiles(MinecraftServer server, ResourceKey<Level> dimension) {
        Path region = DimensionType.getStorageFolder(dimension, server.getWorldPath(LevelResource.ROOT))
                .resolve(REGION_FOLDER);
        if (!Files.isDirectory(region)) {
            return false;
        }

        try (Stream<Path> files = Files.list(region)) {
            return files.anyMatch(file -> file.getFileName().toString().endsWith(REGION_SUFFIX));
        } catch (IOException unreadable) {
            return true;
        }
    }

    private static void writeTable(MinecraftServer server, UnaryOperator<DimensionTable> change) {
        for (ChunkGenerator generator : overworldGenerators(server)) {
            if (generator instanceof ShapeStamp stamp) {
                stamp.exotic_worlds$stampDimensionTable(change.apply(stamp.exotic_worlds$getDimensionTable()));
            }
        }

        StoredDimensions.setDirty(server);
    }

    private static List<ChunkGenerator> overworldGenerators(MinecraftServer server) {
        List<ChunkGenerator> generators = new ArrayList<>(2);
        LevelStem stored = StoredDimensions.getStem(server, LevelStem.OVERWORLD);
        if (stored != null) {
            generators.add(stored.generator());
        }

        LevelStem live = RegistryReads.getValue(getLiveStems(server), LevelStem.OVERWORLD);
        if (live != null && generators.stream().noneMatch(generator -> generator == live.generator())) {
            generators.add(live.generator());
        }

        return generators;
    }

    private static DimensionTable getStoredTable(MinecraftServer server) {
        LevelStem stored = StoredDimensions.getStem(server, LevelStem.OVERWORLD);
        return stored == null ? DimensionTable.EMPTY : ShapedDimensions.getDimensionTable(stored.generator());
    }

    private static boolean isShaped(MinecraftServer server) {
        return !getStoredTable(server).isEmpty() || getLiveStems(server).stream()
                .anyMatch(stem -> GeneratorShapes.getCarriedShape(stem.generator()) != null);
    }

    private static boolean isEndTerrain(MinecraftServer server, ResourceKey<LevelStem> key) {
        LevelStem stem = RegistryReads.getValue(getLiveStems(server), key);
        return stem != null && EndTerrain.isEndTerrain(key, stem.generator());
    }

    private static List<StructureSection> getStructures(MinecraftServer server, ResourceKey<LevelStem> key) {
        LevelStem stem = RegistryReads.getValue(getLiveStems(server), key);
        return stem == null ? List.of() : StructureOffers.of(server.registryAccess(), stem.generator());
    }

    private static double coordinateScale(MinecraftServer server, ResourceKey<LevelStem> key) {
        LevelStem stem = RegistryReads.getValue(getLiveStems(server), key);
        return stem == null ? NO_COORDINATE_SCALE : stem.type().value().coordinateScale();
    }

    private static DimensionTable.Entry getLiveEntry(MinecraftServer server, ResourceKey<LevelStem> key) {
        LevelStem stem = RegistryReads.getValue(getLiveStems(server), key);
        CarriedShape carried = stem == null ? null : GeneratorShapes.getCarriedShape(stem.generator());
        return carried == null ? DimensionTable.Entry.UNWRAPPED : new DimensionTable.Entry(carried);
    }

    private static Stream<ResourceKey<LevelStem>> stems(MinecraftServer server) {
        return getLiveStems(server).registryKeySet().stream().sorted(STEM_ORDER);
    }

    private static Registry<LevelStem> getLiveStems(MinecraftServer server) {
        return RegistryReads.getRegistry(server.registryAccess(), Registries.LEVEL_STEM);
    }

    private static int vanillaIndex(ResourceKey<LevelStem> key) {
        int index = VANILLA_ORDER.indexOf(key);
        return index < 0 ? VANILLA_ORDER.size() : index;
    }

    private DimensionChoices() {
    }
}
