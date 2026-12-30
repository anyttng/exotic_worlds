package com.exoticworlds.core.registry;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

public final class ResourceKeys {
    public static String toIdText(ResourceKey<?> key) {
        return key.identifier().toString();
    }

    public static <T> @Nullable ResourceKey<T> tryParse(ResourceKey<? extends Registry<T>> registry, String idText) {
        Identifier id = Identifier.tryParse(idText);
        return id == null ? null : ResourceKey.create(registry, id);
    }

    private ResourceKeys() {
    }
}
