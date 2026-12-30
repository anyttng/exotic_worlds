package com.exoticworlds.core.world;

import net.minecraft.world.level.LevelHeightAccessor;

public final class BuildHeights {
    public static int getMinY(LevelHeightAccessor level) {
        return level.getMinY();
    }

    public static int getMaxY(LevelHeightAccessor level) {
        return level.getMaxY();
    }

    private BuildHeights() {
    }
}
