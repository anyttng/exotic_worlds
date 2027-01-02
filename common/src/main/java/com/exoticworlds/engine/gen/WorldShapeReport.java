package com.exoticworlds.engine.gen;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.ShapeStamp;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.DimensionTable;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.world.shape.ShapeReport;
import com.exoticworlds.core.world.shape.StemTerrain;
import com.exoticworlds.core.gen.EndTerrain;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.engine.gen.DatapackStemOverrides.StemOverride;
import com.exoticworlds.core.registry.ResourceKeys;
import com.exoticworlds.platform.Platforms;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;

public final class WorldShapeReport {
    private static final String STAMP_SOURCE = "stamp";
    private static final String RESTORED_SOURCE = "restored";
    private static final String STORED_SOURCE = "stored";
    private static final String TABLE_SOURCE = "table";
    private static final String NOT_PERIODIC_NOTE = ", stamped, terrain not periodic";

    public record Line(boolean isBroken, String text) {
    }

    public static List<Line> lines(MinecraftServer server) {
        CarriedShape overworld = GeneratorShapes.getCarriedShape(server.overworld());
        List<Line> lines = new ArrayList<>();
        boolean isAnyWrapped = false;
        for (ServerLevel level : server.getAllLevels()) {
            CarriedShape carried = GeneratorShapes.getCarriedShape(level);
            isAnyWrapped |= carried != null;
            lines.add(carried == null
                    ? new Line(false, unwrappedLine(server, level, overworld))
                    : wrappedLine(server, level, carried.getShape(), overworld));
        }

        return isAnyWrapped ? lines : List.of();
    }

    private static Line wrappedLine(MinecraftServer server, ServerLevel level, ShapeModel shape,
            @Nullable CarriedShape overworld) {
        StemOverride override = getOverride(level);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        Line shapeText = shapeText(shape, new StemTerrain(getStem(level), isEndTerrain(level)),
                overworld == null ? null : overworld.getShape(), seamTerrain(generator));
        return new Line(shapeText.isBroken(), "World shape: " + ResourceKeys.toIdText(level.dimension())
                + " generator=" + generatorId(generator)
                + " shape=" + shapeSource(server, level, override)
                + " " + shapeText.text()
                + datapackOverride(override)
                + tail());
    }

    static Line shapeText(ShapeModel shape, StemTerrain dimension, @Nullable ShapeModel overworld, String seamTerrain) {
        ShapeReport report = shape.getReport();
        StringBuilder text = new StringBuilder(report.describe()).append(seamTerrain);
        boolean isBroken = false;
        for (ShapeReport.Note note : report.getNotes(dimension, overworld)) {
            text.append(note.text());
            isBroken |= note.isBroken();
        }

        return new Line(isBroken, text.toString());
    }

    private static String unwrappedLine(MinecraftServer server, ServerLevel level, @Nullable CarriedShape overworld) {
        return "World shape: " + ResourceKeys.toIdText(level.dimension()) + " not wrapped"
                + " generator=" + generatorId(level.getChunkSource().getGenerator())
                + ", " + unwrappedReason(server, level, overworld)
                + tail();
    }

    private static String unwrappedReason(MinecraftServer server, ServerLevel level, @Nullable CarriedShape overworld) {
        return unwrappedReason(getTableEntry(server, level), overworld,
                new DerivedDimension(getStem(level), isEndTerrain(level),
                        server.overworld().dimensionType().coordinateScale(), level.dimensionType().coordinateScale()));
    }

    static String unwrappedReason(DimensionTable.@Nullable Entry entry, @Nullable CarriedShape overworld,
            DerivedDimension dimension) {
        if (entry != null && !entry.isFromOverworld()) {
            return "the overworld's dimension table leaves it unwrapped";
        }

        return overworld == null
                ? "neither it nor the overworld carries a shape"
                : underivedReason(overworld, dimension);
    }

    private static DimensionTable.@Nullable Entry getTableEntry(MinecraftServer server, ServerLevel level) {
        return ShapedDimensions.getDimensionTable(server.overworld().getChunkSource().getGenerator())
                .getEntry(getStem(level));
    }

    private static String underivedReason(CarriedShape overworld, DerivedDimension dimension) {
        ShapeModel derived = overworld.deriveShape(dimension);
        return derived == null
                ? overworld.getShape().getReport().describeUnderived(dimension)
                : "a derivable " + derived.getReport().describeSize() + " never reached the generator";
    }

    private static String seamTerrain(ChunkGenerator generator) {
        return GeneratorShapes.isTilingAtSeam(generator) ? "" : NOT_PERIODIC_NOTE;
    }

    private static String shapeSource(MinecraftServer server, ServerLevel level, @Nullable StemOverride override) {
        if (override != null) {
            return switch (override.outcome()) {
                case RESHAPED -> RESTORED_SOURCE;
                case STAMPED -> STAMP_SOURCE;
                case REFUSED -> STORED_SOURCE;
            };
        }

        ChunkGenerator generator = level.getChunkSource().getGenerator();
        boolean hasOwnStamp = generator instanceof ShapeStamp stamp && stamp.exotic_worlds$getCarriedShape() != null;
        return !hasOwnStamp && getTableEntry(server, level) != null ? TABLE_SOURCE : STAMP_SOURCE;
    }

    private static @Nullable StemOverride getOverride(ServerLevel level) {
        return DatapackStemOverrides.of(getStem(level));
    }

    private static String datapackOverride(@Nullable StemOverride override) {
        if (override == null) {
            return "";
        }

        return ", a datapack " + override.datapackGenerator() + " " + switch (override.outcome()) {
            case RESHAPED -> "took the stored shape";
            case STAMPED -> "was stamped with the stored shape";
            case REFUSED -> "was refused the stored shape";
        };
    }

    private static String tail() {
        return " | mod=" + Platforms.get().modVersion()
                + " mc=" + GameVersions.getName()
                + " loader=" + Platforms.get().loaderName() + " " + Platforms.get().loaderVersion();
    }

    private static String generatorId(ChunkGenerator generator) {
        return generator.getClass().getSimpleName();
    }

    private static boolean isEndTerrain(ServerLevel level) {
        return EndTerrain.isEndTerrain(getStem(level), level.getChunkSource().getGenerator());
    }

    private static ResourceKey<LevelStem> getStem(ServerLevel level) {
        return Registries.levelToLevelStem(level.dimension());
    }

    private WorldShapeReport() {
    }
}
