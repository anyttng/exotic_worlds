package com.exoticworlds.engine.noise;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.cuboid.CuboidEndIslands;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class PeriodicEndIslands {
    private static final int SECTIONS_PER_CHUNK = 2;
    private static final float MAIN_ISLAND_SIZE = 8.0F;

    public static float heightValue(SimplexNoise islandNoise, WorldFold fold, int blockX, int blockZ) {
        TranslationLattice blockLattice = fold.getBlockLattice();
        float height = mainIslandHeightValue(blockLattice.foldX(blockX, blockZ) / EndIslandHeights.SECTION_WIDTH_BLOCKS,
                blockLattice.foldZ(blockZ) / EndIslandHeights.SECTION_WIDTH_BLOCKS);

        int chunkX = Math.floorDiv(blockX, CoordinateConstants.CHUNK_WIDTH_BLOCKS);
        int chunkZ = Math.floorDiv(blockZ, CoordinateConstants.CHUNK_WIDTH_BLOCKS);
        int subSectionX = Math.floorMod(
                Math.floorDiv(blockX, EndIslandHeights.SECTION_WIDTH_BLOCKS), SECTIONS_PER_CHUNK);
        int subSectionZ = Math.floorMod(
                Math.floorDiv(blockZ, EndIslandHeights.SECTION_WIDTH_BLOCKS), SECTIONS_PER_CHUNK);
        TranslationLattice lattice = fold.getChunkLattice();

        for (int xo = -EndIslandHeights.SEARCH_REACH_CHUNKS; xo <= EndIslandHeights.SEARCH_REACH_CHUNKS; xo++) {
            for (int zo = -EndIslandHeights.SEARCH_REACH_CHUNKS; zo <= EndIslandHeights.SEARCH_REACH_CHUNKS; zo++) {
                long cellX = lattice.foldX(chunkX + xo, chunkZ + zo);
                long cellZ = lattice.foldZ(chunkZ + zo);
                if (EndIslandHeights.isHostingIsland(islandNoise, cellX, cellZ)) {
                    float xd = subSectionX - xo * SECTIONS_PER_CHUNK;
                    float zd = subSectionZ - zo * SECTIONS_PER_CHUNK;
                    height = Math.max(height, EndIslandHeights.islandHeightValue(cellX, cellZ, xd, zd));
                }
            }
        }

        return height;
    }

    public static float cuboidHeightValue(SimplexNoise islandNoise, WorldFold fold, CuboidEndIslands islands,
            int blockX, int blockZ) {
        BlockPos origin = fold.nearestCopy(new BlockPos(blockX, 0, blockZ), BlockPos.ZERO);
        float mainIsland = mainIslandHeightValue((blockX - origin.getX()) / EndIslandHeights.SECTION_WIDTH_BLOCKS,
                (blockZ - origin.getZ()) / EndIslandHeights.SECTION_WIDTH_BLOCKS);
        return Math.max(mainIsland, islands.outerHeightValue(islandNoise, blockX, blockZ));
    }

    private static float mainIslandHeightValue(int sectionX, int sectionZ) {
        return Mth.clamp(
                EndIslandHeights.PEAK_HEIGHT - Mth.sqrt(sectionX * sectionX + sectionZ * sectionZ) * MAIN_ISLAND_SIZE,
                EndIslandHeights.MIN_HEIGHT_VALUE, EndIslandHeights.MAX_HEIGHT_VALUE);
    }

    private PeriodicEndIslands() {
    }
}
