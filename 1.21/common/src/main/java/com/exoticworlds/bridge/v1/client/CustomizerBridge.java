package com.exoticworlds.bridge.v1.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.api.v1.client.ShapeCustomizers;
import com.exoticworlds.core.registry.StartupRegistry;

import net.minecraft.resources.ResourceLocation;

public final class CustomizerBridge {
    private static final StartupRegistry<ResourceLocation, ShapeCustomizers.Customizer> CUSTOMIZERS =
            new StartupRegistry<>("Shape customizers");

    public static void register(ResourceLocation shapeId, ShapeCustomizers.Customizer customizer) {
        CUSTOMIZERS.register(shapeId, customizer);
    }

    public static ShapeCustomizers.@Nullable Customizer of(ResourceLocation shapeId) {
        return CUSTOMIZERS.getEntries().get(shapeId);
    }

    private CustomizerBridge() {
    }
}
