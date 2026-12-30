package com.exoticworlds.core.world;

import net.minecraft.world.level.LevelHeightAccessor;

public final class LevelHeights {
    public static int getMinSectionY(LevelHeightAccessor level) {
        return level.getMinSectionY();
    }

    private LevelHeights() {
    }
}
