package com.exoticworlds.core.world.shape;

import java.util.Optional;
import java.util.function.Function;

import com.exoticworlds.core.registry.StartupRegistry;

import net.minecraft.resources.ResourceLocation;

public final class LegacyShapeIds {
    private static final String KEY = "legacy_shape_ids";

    private static final StartupRegistry<String, Function<ShapeModel, Optional<ResourceLocation>>> READERS =
            new StartupRegistry<>("Legacy shape ids");

    public static void register(Function<ShapeModel, Optional<ResourceLocation>> reader) {
        READERS.register(KEY, reader);
    }

    public static Optional<ResourceLocation> recognize(ShapeModel shape) {
        Function<ShapeModel, Optional<ResourceLocation>> reader = READERS.getEntries().get(KEY);
        return reader == null ? Optional.empty() : reader.apply(shape);
    }

    private LegacyShapeIds() {
    }
}
