package com.exoticworlds.engine.fold;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;

public final class SeamBorderCache {
    private @Nullable Held held;

    public SeamBorder get(WorldFold fold, double minX, double maxX, double minZ, double maxZ) {
        Held present = this.held;
        if (present == null || !present.isFor(fold, minX, maxX, minZ, maxZ)) {
            present = new Held(fold, minX, maxX, minZ, maxZ,
                    ShapeMechanics.of(fold).createBorder(minX, maxX, minZ, maxZ));
            this.held = present;
        }

        return present.border;
    }

    private record Held(WorldFold fold, double minX, double maxX, double minZ, double maxZ, SeamBorder border) {
        private boolean isFor(WorldFold fold, double minX, double maxX, double minZ, double maxZ) {
            return this.fold == fold && this.minX == minX && this.maxX == maxX && this.minZ == minZ && this.maxZ == maxZ;
        }
    }
}
