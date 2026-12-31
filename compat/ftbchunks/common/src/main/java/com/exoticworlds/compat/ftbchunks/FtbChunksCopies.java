package com.exoticworlds.compat.ftbchunks;

import java.util.LinkedHashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

import dev.ftb.mods.ftblibrary.math.XZ;

public final class FtbChunksCopies {
    public static ChunkPos nearestChunk(ChunkPos ref, ChunkPos chunk) {
        return nearestChunk(ClientFolds.getCurrent(), ref, chunk);
    }

    static ChunkPos nearestChunk(@Nullable WorldFold fold, ChunkPos ref, ChunkPos chunk) {
        if (fold == null) {
            return chunk;
        }

        BlockPos origin = chunk.getWorldPosition();
        BlockPos nearest = fold.nearestCopy(ref.getWorldPosition(), origin);
        return nearest == origin ? chunk : ChunkPositions.containing(nearest);
    }

    public static Set<XZ> canonicalRegions(int regionX, int regionZ) {
        return canonicalRegions(ClientFolds.getCurrent(), regionX, regionZ);
    }

    static Set<XZ> canonicalRegions(@Nullable WorldFold fold, int regionX, int regionZ) {
        int minX = regionX * FtbChunksFold.REGION_BLOCKS;
        int minZ = regionZ * FtbChunksFold.REGION_BLOCKS;
        long[] cells = WorldCopies.Window.of(fold, minX, minZ, minX + FtbChunksFold.REGION_BLOCKS,
                minZ + FtbChunksFold.REGION_BLOCKS).canonicalCells(FtbChunksFold.REGION_BLOCKS);
        Set<XZ> regions = new LinkedHashSet<>();
        for (long cell : cells) {
            ChunkPos region = ChunkPositions.unpack(cell);
            regions.add(XZ.of(ChunkPositions.getX(region), ChunkPositions.getZ(region)));
        }

        return regions;
    }

    private FtbChunksCopies() {
    }
}
