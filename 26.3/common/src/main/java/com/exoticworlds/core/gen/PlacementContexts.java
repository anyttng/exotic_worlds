package com.exoticworlds.core.gen;

import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.placement.PlacementContext;

public final class PlacementContexts {
    public static WorldGenLevel getLevel(PlacementContext context) {
        return context.getLevel();
    }

    private PlacementContexts() {
    }
}
