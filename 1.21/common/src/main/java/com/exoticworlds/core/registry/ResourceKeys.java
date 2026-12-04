package com.exoticworlds.core.registry;

import net.minecraft.resources.ResourceKey;

public final class ResourceKeys {
    public static String toIdText(ResourceKey<?> key) {
        return key.location().toString();
    }

    private ResourceKeys() {
    }
}
