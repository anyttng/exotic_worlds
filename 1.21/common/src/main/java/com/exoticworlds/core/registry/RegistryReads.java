package com.exoticworlds.core.registry;

import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;

public final class RegistryReads {
    public static <T> Registry<T> getRegistry(RegistryAccess access, ResourceKey<? extends Registry<? extends T>> key) {
        return access.registryOrThrow(key);
    }

    public static <T> Stream<Holder.Reference<T>> streamHolders(Registry<T> registry) {
        return registry.holders();
    }

    public static <T> @Nullable T getValue(Registry<T> registry, ResourceKey<T> key) {
        return registry.get(key);
    }

    private RegistryReads() {
    }
}
