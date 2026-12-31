package com.exoticworlds.core.fold;

import java.util.function.Function;

import org.jspecify.annotations.Nullable;

public final class FoldSlot {
    private volatile @Nullable Object held;

    public <T> T getOrCreate(Class<T> type, WorldFold fold, Function<WorldFold, T> factory) {
        Object present = this.held;
        return type.cast(present != null ? present : create(fold, factory));
    }

    private synchronized Object create(WorldFold fold, Function<WorldFold, ?> factory) {
        Object present = this.held;
        if (present == null) {
            present = factory.apply(fold);
            this.held = present;
        }

        return present;
    }
}
