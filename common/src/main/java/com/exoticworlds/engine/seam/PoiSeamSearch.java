package com.exoticworlds.engine.seam;

import java.util.Comparator;
import java.util.stream.Stream;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.CoordinateConstants;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class PoiSeamSearch {
    public static Stream<ChunkPos> chunksAround(WorldFold fold, ChunkPos center, int radiusChunks) {
        Stream<ChunkPos> wrapped = ChunkPos.rangeClosed(center, radiusChunks)
                .map(chunkPos -> fold.foldFrom(center, chunkPos));

        if (!fold.isReachingNeighborTwice() && !fold.isFoldedOntoItself(coveredBlocks(center, radiusChunks))) {
            return wrapped;
        }

        LongSet seen = new LongOpenHashSet();
        return wrapped.filter(chunkPos -> seen.add(ChunkPositions.pack(chunkPos)));
    }

    public static boolean isWithinSquare(WorldFold fold, BlockPos center, int radiusBlocks, BlockPos pos) {
        BlockPos nearest = fold.nearestCopy(center, pos);
        return Math.abs(nearest.getX() - center.getX()) <= radiusBlocks
                && Math.abs(nearest.getZ() - center.getZ()) <= radiusBlocks;
    }

    public static Comparator<BlockPos> byDistance(WorldFold fold, BlockPos center) {
        return Comparator.comparingDouble(pos -> SeamRange.sqr(fold, center, pos));
    }

    private static BoundingBox coveredBlocks(ChunkPos center, int radiusChunks) {
        int radiusBlocks = radiusChunks * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
        return new BoundingBox(center.getMinBlockX() - radiusBlocks, 0, center.getMinBlockZ() - radiusBlocks,
                center.getMaxBlockX() + radiusBlocks, 0, center.getMaxBlockZ() + radiusBlocks);
    }

    private PoiSeamSearch() {
    }
}
