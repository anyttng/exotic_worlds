package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.EndIslandHeights;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.levelgen.synth.SimplexNoise;

record PeriodicEndIslands(TranslationLattice chunkLattice, SimplexNoise islandNoise) implements EndIslandField {
    private static final int SECTIONS_PER_CHUNK = 2;

    @Override
    public float outerHeightValue(int blockX, int blockZ) {
        float height = EndIslandHeights.MIN_HEIGHT_VALUE;

        int chunkX = Math.floorDiv(blockX, CoordinateConstants.CHUNK_WIDTH_BLOCKS);
        int chunkZ = Math.floorDiv(blockZ, CoordinateConstants.CHUNK_WIDTH_BLOCKS);
        int sectionX = Math.floorMod(Math.floorDiv(blockX, EndIslandHeights.SECTION_WIDTH_BLOCKS), SECTIONS_PER_CHUNK);
        int sectionZ = Math.floorMod(Math.floorDiv(blockZ, EndIslandHeights.SECTION_WIDTH_BLOCKS), SECTIONS_PER_CHUNK);
        TranslationLattice lattice = this.chunkLattice;
        SimplexNoise noise = this.islandNoise;

        for (int xo = -EndIslandHeights.SEARCH_REACH_CHUNKS; xo <= EndIslandHeights.SEARCH_REACH_CHUNKS; xo++) {
            for (int zo = -EndIslandHeights.SEARCH_REACH_CHUNKS; zo <= EndIslandHeights.SEARCH_REACH_CHUNKS; zo++) {
                long cellX = lattice.foldX(chunkX + xo, chunkZ + zo);
                long cellZ = lattice.foldZ(chunkZ + zo);
                if (EndIslandHeights.isHostingIsland(noise, cellX, cellZ)) {
                    float xd = sectionX - xo * SECTIONS_PER_CHUNK;
                    float zd = sectionZ - zo * SECTIONS_PER_CHUNK;
                    height = Math.max(height, EndIslandHeights.islandHeightValue(cellX, cellZ, xd, zd));
                }
            }
        }

        return height;
    }
}
