package com.exoticworlds.engine.fold;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.world.level.ChunkPos;

public sealed interface ChunkViewSweep {
    int NEIGHBOR_RING = 1;

    record OverBoth(int minX, int minZ, int maxX, int maxZ) implements ChunkViewSweep {}

    record EachAlone() implements ChunkViewSweep {}

    static ChunkViewSweep between(WorldFold fold, ChunkPos previousCenter, int previousViewDistanceChunks,
            ChunkPos nextCenter, int nextViewDistanceChunks) {
        ChunkPos nearestNextCenter = fold.nearestCopy(previousCenter, nextCenter);
        int previousChunkX = ChunkPositions.getX(previousCenter);
        int previousChunkZ = ChunkPositions.getZ(previousCenter);
        int nextChunkX = ChunkPositions.getX(nearestNextCenter);
        int nextChunkZ = ChunkPositions.getZ(nearestNextCenter);
        int previousRadiusChunks = previousViewDistanceChunks + NEIGHBOR_RING;
        int nextRadiusChunks = nextViewDistanceChunks + NEIGHBOR_RING;

        long reachChunks = (long) previousRadiusChunks + nextRadiusChunks;
        if (Math.abs((long) nextChunkX - previousChunkX) > reachChunks
                || Math.abs((long) nextChunkZ - previousChunkZ) > reachChunks) {
            return new EachAlone();
        }

        return new OverBoth(
                Math.min(previousChunkX - previousRadiusChunks, nextChunkX - nextRadiusChunks),
                Math.min(previousChunkZ - previousRadiusChunks, nextChunkZ - nextRadiusChunks),
                Math.max(previousChunkX + previousRadiusChunks, nextChunkX + nextRadiusChunks),
                Math.max(previousChunkZ + previousRadiusChunks, nextChunkZ + nextRadiusChunks));
    }
}
