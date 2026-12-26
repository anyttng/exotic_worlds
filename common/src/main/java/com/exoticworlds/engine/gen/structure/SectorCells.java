package com.exoticworlds.engine.gen.structure;

import java.util.List;

import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.world.level.ChunkPos;

sealed interface SectorCells permits LatticeSectorCells, SplitSectorCells {
    record Read(int cellX, int cellZ, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
        static Read whole(int cellX, int cellZ) {
            return new Read(cellX, cellZ, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE);
        }

        boolean isHolding(ChunkPos chunk) {
            return ChunkPositions.getX(chunk) >= this.minChunkX && ChunkPositions.getX(chunk) <= this.maxChunkX
                    && ChunkPositions.getZ(chunk) >= this.minChunkZ && ChunkPositions.getZ(chunk) <= this.maxChunkZ;
        }
    }

    int getOffsetCap();

    List<Read> reads(int x, int z);
}
