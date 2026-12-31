package com.exoticworlds.shape.cuboid.stretch.client;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.ExoticWorlds;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;

final class StretchedCopies<P> {
    private final Reference2ObjectOpenHashMap<P, Optional<P>> copies = new Reference2ObjectOpenHashMap<>();
    private final Function<P, Optional<P>> copier;
    private boolean hasFailed;

    StretchedCopies(Function<P, Optional<P>> copier) {
        this.copier = copier;
    }

    boolean hasFailed() {
        return this.hasFailed;
    }

    P choose(P pipeline, Predicate<P> isCompiled) {
        P copy = CuboidStretch.isActive() ? copyOf(pipeline, isCompiled) : null;
        return copy == null ? pipeline : copy;
    }

    @Nullable P copyOf(P pipeline, Predicate<P> isCompiled) {
        P copy = this.copies.computeIfAbsent(pipeline, this.copier).orElse(null);
        if (copy == null || isCompiled.test(copy)) {
            return copy;
        }

        ExoticWorlds.LOGGER.error("The cuboid copy of terrain pipeline {} did not compile, the game's own is drawn",
                pipeline);
        this.copies.put(pipeline, Optional.empty());
        this.hasFailed = true;
        return null;
    }
}
