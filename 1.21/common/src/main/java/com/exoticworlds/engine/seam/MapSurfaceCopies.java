package com.exoticworlds.engine.seam;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class MapSurfaceCopies {
    private static Copies bound = Copies.NONE;

    public record Copies(int reachLaps, BoundingBox painted) {
        public static final Copies NONE = new Copies(0, BoundingBox.infinite());

        public Copies {
            if (reachLaps < 0) {
                throw new IllegalArgumentException("A copy reach is never negative, got " + reachLaps);
            }
        }
    }

    public static Copies bind(Copies copies) {
        Copies previous = bound;
        bound = copies;
        return previous;
    }

    public static void restore(Copies previous) {
        bound = previous;
    }

    public static Copies getCurrent() {
        return bound;
    }

    private MapSurfaceCopies() {
    }
}
