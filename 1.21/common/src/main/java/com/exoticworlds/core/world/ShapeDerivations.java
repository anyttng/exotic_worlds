package com.exoticworlds.core.world;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.registry.StartupRegistry;

import net.minecraft.resources.ResourceLocation;

public final class ShapeDerivations {
    private static final StartupRegistry<ResourceLocation, Rule> RULES = new StartupRegistry<>("Shape derivations");

    @FunctionalInterface
    public interface Rule {
        @Nullable ShapeModel derive(ShapeModel overworld, DerivedDimension dimension);
    }

    public static void register(ResourceLocation shape, Rule rule) {
        RULES.register(shape, rule);
    }

    public static @Nullable FlatShape derive(@Nullable ResourceLocation overworldShape, @Nullable ShapeModel overworld,
            DerivedDimension dimension) {
        return deriveShape(overworldShape, overworld, dimension) instanceof FlatShape derived ? derived : null;
    }

    public static @Nullable ShapeModel deriveShape(@Nullable ResourceLocation overworldShape,
            @Nullable ShapeModel overworld, DerivedDimension dimension) {
        if (overworld == null || !overworld.canDeriveDimensions()) {
            return null;
        }

        Rule rule = overworldShape == null ? null : RULES.getEntries().get(overworldShape);
        return rule != null ? rule.derive(overworld, dimension) : overworld.deriveDimension(dimension);
    }

    private ShapeDerivations() {
    }
}
