package com.exoticworlds.core.world;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.registry.StartupRegistry;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

public final class ShapeDerivations {
    private static final StartupRegistry<ResourceLocation, Rule> RULES = new StartupRegistry<>("Shape derivations");

    @FunctionalInterface
    public interface Rule {
        @Nullable FlatShape derive(FlatShape overworld, DerivedDimension dimension);
    }

    public static void register(ResourceLocation shape, Rule rule) {
        RULES.register(shape, rule);
    }

    public static @Nullable FlatShape derive(@Nullable ResourceLocation overworldShape, @Nullable FlatShape overworld,
            DerivedDimension dimension) {
        if (overworld == null || overworld.mirror() != null || !isLooping(overworld)) {
            return null;
        }

        Rule rule = overworldShape == null ? null : RULES.getEntries().get(overworldShape);
        return rule != null
                ? rule.derive(overworld, dimension)
                : LegacyDerivation.derive(overworld, dimension.overworldScale(), dimension.coordinateScale());
    }

    private static boolean isLooping(FlatShape spans) {
        return spans.bounds().isLooped(Direction.Axis.X) || spans.bounds().isLooped(Direction.Axis.Z);
    }

    private ShapeDerivations() {
    }
}
