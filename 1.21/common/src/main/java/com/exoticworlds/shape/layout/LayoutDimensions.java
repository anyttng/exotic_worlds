package com.exoticworlds.shape.layout;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.world.shape.DimensionTable;
import com.exoticworlds.core.world.shape.LegacyShapeIds;
import com.exoticworlds.core.world.NetherScales;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.engine.gen.ShapedDimensions;
import com.exoticworlds.shape.dimension.DeclaredShapes;
import com.exoticworlds.shape.feature.OptionFeatures;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;

public final class LayoutDimensions {

    public static WorldDimensions apply(WorldDimensions dimensions, WorldLayout layout) {
        ResourceLocation overworldId = getShapeId(layout.overworld(), null);
        WorldDimensions shaped = withShape(dimensions, LevelStem.OVERWORLD, overworldId, layout.overworld().spans(),
                layout.overworld().options());
        shaped = withShape(shaped, LevelStem.NETHER, getShapeId(layout.nether(), overworldId), layout.getNetherSpans(),
                layout.nether().options());
        shaped = withShape(shaped, LevelStem.END, getShapeId(layout.end(), overworldId), layout.getEndSpans(),
                layout.end().options());
        return layout.modDimensions().isEmpty()
                ? shaped
                : ShapedDimensions.withDimensionTable(shaped, tableOf(layout.modDimensions()));
    }

    public static @Nullable WorldLayout read(WorldDimensions dimensions) {
        DimensionLayout overworld = readStem(dimensions, LevelStem.OVERWORLD);
        DimensionLayout nether = readStem(dimensions, LevelStem.NETHER);
        DimensionLayout end = readStem(dimensions, LevelStem.END);
        Map<ResourceKey<LevelStem>, DimensionLayout> modDimensions =
                readTable(ShapedDimensions.getDimensionTable(dimensions));
        if (overworld == null || nether == null || end == null || modDimensions == null) {
            return null;
        }

        boolean isWrapped = overworld.spans() != null || nether.spans() != null || end.spans() != null;
        return isWrapped || !modDimensions.isEmpty() ? derived(overworld, nether, end, modDimensions) : null;
    }

    public static WorldLayout ofRows(Map<ResourceKey<LevelStem>, DimensionTable.Entry> rows) {
        Map<ResourceKey<LevelStem>, DimensionLayout> modDimensions = new HashMap<>();
        rows.forEach((key, entry) -> {
            DimensionLayout layout = DimensionTable.isVanillaStem(key) || entry.isFromOverworld() ? null : layoutOf(entry);
            if (layout != null) {
                modDimensions.put(key, layout);
            }
        });
        return derived(vanillaRow(rows, LevelStem.OVERWORLD), vanillaRow(rows, LevelStem.NETHER),
                vanillaRow(rows, LevelStem.END), modDimensions);
    }

    private static DimensionLayout vanillaRow(Map<ResourceKey<LevelStem>, DimensionTable.Entry> rows,
            ResourceKey<LevelStem> key) {
        DimensionTable.Entry entry = rows.get(key);
        DimensionLayout layout = entry == null ? null : layoutOf(entry);
        return layout != null ? layout : DimensionLayout.normal(OptionFeatures.newWorldOptions());
    }

    private static WorldLayout derived(DimensionLayout overworld, DimensionLayout nether, DimensionLayout end,
            Map<ResourceKey<LevelStem>, DimensionLayout> modDimensions) {
        ShapeModel spans = overworld.spans();
        if (spans == null) {
            return new WorldLayout(overworld, nether, end, modDimensions, NetherScales.DEFAULT);
        }

        if (!spans.canDeriveDimensions()) {
            return new WorldLayout(overworld, fromOverworldIfNormal(nether), fromOverworldIfNormal(end), modDimensions,
                    NetherScales.DEFAULT);
        }

        Integer netherScale = netherScaleOf(overworld, spans.getNetherScales(), nether.spans());
        ShapeModel derivedEnd = WorldLayout.derivedEnd(overworld);
        return new WorldLayout(overworld,
                netherScale == null ? nether : DimensionLayout.fromOverworld(nether.options()),
                derivedEnd != null && Objects.equals(derivedEnd, end.spans()) ?DimensionLayout.fromOverworld(end.options()) : end,
                modDimensions, netherScale == null ? NetherScales.DEFAULT : netherScale);
    }

    private static DimensionLayout fromOverworldIfNormal(DimensionLayout read) {
        return read.mode() == DimensionMode.NORMAL ? DimensionLayout.fromOverworld(read.options()) : read;
    }

    private static @Nullable Integer netherScaleOf(DimensionLayout overworld, List<Integer> scales,
            @Nullable ShapeModel nether) {
        for (int scale : scales) {
            if (Objects.equals(WorldLayout.derivedNether(overworld, scale), nether)) {
                return scale;
            }
        }

        return null;
    }

    private static @Nullable DimensionLayout readStem(WorldDimensions dimensions, ResourceKey<LevelStem> key) {
        CarriedShape carried = ShapedDimensions.getCarriedShape(dimensions, key);
        if (carried == null) {
            return DimensionLayout.normal(OptionFeatures.newWorldOptions());
        }

        ShapeModel spans = carried.getShape();
        return spans.verifyFoldable().isError()
                ? null
                : layoutOf(spans, carried.getShapeId(), carried.getOptions());
    }

    private static @Nullable Map<ResourceKey<LevelStem>, DimensionLayout> readTable(DimensionTable table) {
        Map<ResourceKey<LevelStem>, DimensionLayout> modDimensions = new HashMap<>();
        for (Map.Entry<ResourceKey<LevelStem>, DimensionTable.Entry> row : table.getEntries().entrySet()) {
            if (row.getValue().isFromOverworld()) {
                continue;
            }

            DimensionLayout layout = layoutOf(row.getValue());
            if (layout == null) {
                return null;
            }

            modDimensions.put(row.getKey(), layout);
        }

        return modDimensions;
    }

    private static @Nullable DimensionLayout layoutOf(DimensionTable.Entry entry) {
        CarriedShape carried = entry.carried();
        if (carried == null) {
            return DimensionLayout.normal(OptionFeatures.newWorldOptions());
        }

        ShapeModel shape = carried.getShape();
        if (shape.verifyFoldable().isError()) {
            return null;
        }

        return layoutOf(shape, carried.getShapeId(), carried.getOptions());
    }

    private static DimensionLayout layoutOf(ShapeModel spans, Optional<ResourceLocation> stored, ShapeOptions options) {
        return stored.filter(id -> DeclaredShapes.of(id) != null)
                .or(() -> LegacyShapeIds.recognize(spans))
                .map(id -> DimensionLayout.shaped(id, spans, options))
                .orElseGet(() -> DimensionLayout.normal(options));
    }

    private static DimensionTable tableOf(Map<ResourceKey<LevelStem>, DimensionLayout> modDimensions) {
        Map<ResourceKey<LevelStem>, DimensionTable.Entry> entries = new HashMap<>();
        modDimensions.forEach((key, layout) -> entries.put(key, entryOf(layout)));
        return DimensionTable.of(entries);
    }

    public static DimensionTable.Entry entryOf(DimensionLayout layout) {
        if (layout.mode() == DimensionMode.FROM_OVERWORLD) {
            return DimensionTable.Entry.FROM_OVERWORLD;
        }

        ShapeModel spans = layout.spans();
        return spans == null
                ? DimensionTable.Entry.UNWRAPPED
                : new DimensionTable.Entry(carried(getShapeId(layout, null), spans, layout.options()));
    }

    private static WorldDimensions withShape(WorldDimensions dimensions, ResourceKey<LevelStem> key,
            @Nullable ResourceLocation shapeId, @Nullable ShapeModel spans, ShapeOptions options) {
        return spans == null
                ? dimensions
                : ShapedDimensions.withShape(dimensions, key, carried(shapeId, spans, options));
    }

    private static CarriedShape carried(@Nullable ResourceLocation shapeId, ShapeModel spans, ShapeOptions options) {
        return new CarriedShape(shapeId, spans, options);
    }

    private static @Nullable ResourceLocation getShapeId(DimensionLayout layout, @Nullable ResourceLocation overworldId) {
        return layout.mode() == DimensionMode.FROM_OVERWORLD ? overworldId : layout.shape();
    }

    private LayoutDimensions() {
    }
}
