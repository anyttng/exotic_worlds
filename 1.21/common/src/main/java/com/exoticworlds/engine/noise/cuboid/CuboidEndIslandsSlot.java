package com.exoticworlds.engine.noise.cuboid;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;

public final class CuboidEndIslandsSlot {
    private record Held(WorldFold fold, CuboidEndIslands islands) {
    }

    private volatile @Nullable Held held;

    public CuboidEndIslands getIslands(WorldFold fold, CuboidAtlas atlas) {
        Held current = this.held;
        if (current != null && current.fold() == fold) {
            return current.islands();
        }

        CuboidEndIslands built = CuboidEndIslands.of(atlas);
        this.held = new Held(fold, built);
        return built;
    }
}
