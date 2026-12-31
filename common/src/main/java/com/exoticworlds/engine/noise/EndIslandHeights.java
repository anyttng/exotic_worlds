package com.exoticworlds.engine.noise;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class EndIslandHeights {
    public static final int SECTION_WIDTH_BLOCKS = 8;
    public static final int SEARCH_REACH_CHUNKS = 12;

    public static final float PEAK_HEIGHT = 100.0F;
    public static final float MIN_HEIGHT_VALUE = -100.0F;
    public static final float MAX_HEIGHT_VALUE = 80.0F;

    private static final long OUTER_ISLAND_MIN_SQR_DISTANCE_CHUNKS = 4096L;
    private static final float ISLAND_NOISE_THRESHOLD = -0.9F;

    private static final float ISLAND_SIZE_X_FACTOR = 3439.0F;
    private static final float ISLAND_SIZE_Z_FACTOR = 147.0F;
    private static final float ISLAND_SIZE_SPREAD = 13.0F;
    private static final float ISLAND_SIZE_MIN = 9.0F;

    private static final double ZERO_DENSITY_HEIGHT_VALUE = 8.0;
    private static final double HEIGHT_VALUE_PER_DENSITY = 128.0;

    public static boolean isHostingIsland(SimplexNoise islandNoise, long cellX, long cellZ) {
        return cellX * cellX + cellZ * cellZ > OUTER_ISLAND_MIN_SQR_DISTANCE_CHUNKS
                && SimplexReads.get(islandNoise, (double) cellX, (double) cellZ) < ISLAND_NOISE_THRESHOLD;
    }

    public static float islandHeightValue(long cellX, long cellZ, float sectionsX, float sectionsZ) {
        float islandSize = (Mth.abs((float) cellX) * ISLAND_SIZE_X_FACTOR
                + Mth.abs((float) cellZ) * ISLAND_SIZE_Z_FACTOR) % ISLAND_SIZE_SPREAD + ISLAND_SIZE_MIN;
        return Math.clamp(PEAK_HEIGHT - Mth.sqrt(sectionsX * sectionsX + sectionsZ * sectionsZ) * islandSize,
                MIN_HEIGHT_VALUE, MAX_HEIGHT_VALUE);
    }

    public static double density(float heightValue) {
        return (heightValue - ZERO_DENSITY_HEIGHT_VALUE) / HEIGHT_VALUE_PER_DENSITY;
    }

    private EndIslandHeights() {
    }
}
