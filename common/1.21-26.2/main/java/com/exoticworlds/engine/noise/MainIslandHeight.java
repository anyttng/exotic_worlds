package com.exoticworlds.engine.noise;

import net.minecraft.util.Mth;

public final class MainIslandHeight {
    private static final float MAIN_ISLAND_SIZE = 8.0F;

    public static float heightValue(int blocksFromCenterX, int blocksFromCenterZ) {
        int sectionX = blocksFromCenterX / EndIslandHeights.SECTION_WIDTH_BLOCKS;
        int sectionZ = blocksFromCenterZ / EndIslandHeights.SECTION_WIDTH_BLOCKS;
        return Mth.clamp(
                EndIslandHeights.PEAK_HEIGHT - Mth.sqrt(sectionX * sectionX + sectionZ * sectionZ) * MAIN_ISLAND_SIZE,
                EndIslandHeights.MIN_HEIGHT_VALUE, EndIslandHeights.MAX_HEIGHT_VALUE);
    }

    private MainIslandHeight() {
    }
}
