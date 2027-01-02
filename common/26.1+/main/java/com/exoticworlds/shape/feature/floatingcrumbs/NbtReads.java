package com.exoticworlds.shape.feature.floatingcrumbs;

import org.jspecify.annotations.Nullable;

import net.minecraft.nbt.CompoundTag;

public final class NbtReads {
    public static int getInt(CompoundTag tag, String key, int fallback) {
        return tag.getIntOr(key, fallback);
    }

    public static int @Nullable [] getIntArray(CompoundTag tag, String key) {
        return tag.getIntArray(key).orElse(null);
    }

    public static long @Nullable [] getLongArray(CompoundTag tag, String key) {
        return tag.getLongArray(key).orElse(null);
    }

    public static @Nullable CompoundTag getCompound(CompoundTag tag, String key) {
        return tag.getCompound(key).orElse(null);
    }

    private NbtReads() {
    }
}
