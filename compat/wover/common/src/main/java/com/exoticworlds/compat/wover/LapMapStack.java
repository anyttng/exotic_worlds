package com.exoticworlds.compat.wover;

import java.util.List;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;

public final class LapMapStack<T> {
    private final WorldFold fold;

    private final List<LapMap<T>> layers;

    private final Predicate<T> vertical;

    public LapMapStack(WorldFold fold, List<LapMap<T>> layers, Predicate<T> vertical) {
        this.fold = fold;
        this.layers = List.copyOf(layers);
        this.vertical = vertical;
        for (LapMap<T> layer : this.layers) {
            layer.joinStack(this);
        }
    }

    public boolean isCovering(WorldFold fold) {
        return this.fold == fold;
    }

    T biomeAt(LapMap<T> layer, double blockX, double blockZ) {
        @Nullable T own = null;
        for (LapMap<T> other : this.layers) {
            T picked = other.pickAt(blockX, blockZ);
            if (this.vertical.test(picked)) {
                return picked;
            }

            if (other == layer) {
                own = picked;
            }
        }

        return own != null ? own : layer.pickAt(blockX, blockZ);
    }
}
