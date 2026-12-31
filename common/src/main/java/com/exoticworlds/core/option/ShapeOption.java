package com.exoticworlds.core.option;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

public record ShapeOption<T>(String key, int position, Codec<T> codec, T defaultValue, @Nullable Former<T> former) {
    public record Former<T>(String key, Codec<T> codec) {
    }

    public ShapeOption(String key, int position, Codec<T> codec, T defaultValue) {
        this(key, position, codec, defaultValue, null);
    }
}
