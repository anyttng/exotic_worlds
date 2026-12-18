package com.exoticworlds.shape.dimension;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.feature.ShapeFeatures;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.world.ShapeModel;
import com.exoticworlds.core.registry.NamespaceOrder;
import com.exoticworlds.core.registry.StartupRegistry;
import com.exoticworlds.core.world.ShapeDerivations;

import net.minecraft.resources.ResourceLocation;

public final class DeclaredShapes {
    private static final String TORUS_PATH = "torus";
    private static final String CYLINDER_PATH = "cylinder";
    private static final String CUBOID_PATH = "cuboid";

    public static final ResourceLocation TORUS = ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, TORUS_PATH);
    public static final ResourceLocation CYLINDER = ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, CYLINDER_PATH);
    public static final ResourceLocation CUBOID = ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, CUBOID_PATH);

    private static final StartupRegistry<ResourceLocation, DimensionShape> SHAPES =
            new StartupRegistry<>("Dimension shapes");

    private static final String PRESET_DEFAULT_KEY = "preset_default";

    private static final StartupRegistry<String, DimensionShape> PRESET_DEFAULT =
            new StartupRegistry<>("Preset default shape");

    public static void register(DimensionShape shape) {
        SHAPES.register(shape.getId(), shape);
        ShapeDerivations.register(shape.getId(), shape::derive);
    }

    public static void registerPresetDefault(DimensionShape shape) {
        PRESET_DEFAULT.register(PRESET_DEFAULT_KEY, shape);
    }

    public static @Nullable DimensionShape getPresetDefault() {
        return PRESET_DEFAULT.getEntries().get(PRESET_DEFAULT_KEY);
    }

    public static List<DimensionShape> getAll() {
        return NamespaceOrder.sorted(SHAPES.getEntries().values(), shape -> shape.getId().getNamespace());
    }

    public static @Nullable DimensionShape of(ResourceLocation id) {
        return SHAPES.getEntries().get(id);
    }

    public static @Nullable ShapeModel resolve(DimensionShape shape, DimensionContext context) {
        ShapeModel resolved = shape.spans(context);
        return resolved instanceof FlatShape flat && flat.getIdentification() == FlatShape.Identification.RECTANGLE
                ? null
                : resolved;
    }

    public static void warnOfUnknownShapes() {
        unknownShapes(ShapeFeatures.getShapes(), SHAPES.getEntries().keySet()).forEach(
                unknown -> ExoticWorlds.LOGGER.warn("[ew/feature] unknown_shape shape={}", unknown));
    }

    static List<ResourceLocation> unknownShapes(Collection<ResourceLocation> attachedTo, Set<ResourceLocation> known) {
        return attachedTo.stream().filter(shape -> !known.contains(shape)).toList();
    }

    private DeclaredShapes() {
    }
}
