package com.exoticworlds.compat.xaero;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.world.level.ChunkPos;

public final class XaeroHighlightRefresh {
    private static final int TILE_CHUNK_BLOCKS = 64;
    private static final int REGION_BLOCKS = 512;
    private static final int REGION_TILE_CHUNKS = REGION_BLOCKS / TILE_CHUNK_BLOCKS;

    public static ChunkPos regionOnCanvas(int regionX, int regionZ, int canvasTileX, int canvasTileZ,
            int canvasTiles) {
        return regionOnCanvas(ClientFolds.getCurrent(), regionX, regionZ, canvasTileX, canvasTileZ, canvasTiles);
    }

    static ChunkPos regionOnCanvas(@Nullable WorldFold fold, int regionX, int regionZ, int canvasTileX,
            int canvasTileZ, int canvasTiles) {
        ChunkPos requested = new ChunkPos(regionX, regionZ);
        if (fold == null) {
            return requested;
        }

        int minX = canvasTileX * TILE_CHUNK_BLOCKS;
        int minZ = canvasTileZ * TILE_CHUNK_BLOCKS;
        int sideBlocks = canvasTiles * TILE_CHUNK_BLOCKS;
        long key = ChunkPositions.pack(requested);
        for (long shown : WorldCopies.Window.of(fold, minX, minZ, minX + sideBlocks, minZ + sideBlocks)
                .canonicalCells(REGION_BLOCKS)) {
            if (shown == key) {
                return new ChunkPos(Math.floorDiv(canvasTileX, REGION_TILE_CHUNKS),
                        Math.floorDiv(canvasTileZ, REGION_TILE_CHUNKS));
            }
        }

        return requested;
    }

    private XaeroHighlightRefresh() {
    }
}
