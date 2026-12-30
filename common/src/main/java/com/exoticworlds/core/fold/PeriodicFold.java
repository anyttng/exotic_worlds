package com.exoticworlds.core.fold;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.world.WorldLoopBounds.AxisBounds;
import com.exoticworlds.core.world.WorldLoopBounds;

import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;

public interface PeriodicFold extends WorldFold {
    int WIDEST_NEIGHBOR_GAP_CHUNKS = 2;

    static @Nullable PeriodicFold of(@Nullable WorldFold fold) {
        return fold instanceof PeriodicFold periodic ? periodic : null;
    }

    static PeriodicFold require(WorldFold fold) {
        if (fold instanceof PeriodicFold periodic) {
            return periodic;
        }

        throw new IllegalStateException("The world's shape has no period");
    }

    @Override
    WorldLoopBounds getBounds();

    // mc/26.3: Map Frontiers reads a period through it, up to this line.
    @Override
    boolean isDecomposedPerAxis();

    @Override
    TranslationLattice getBlockLattice();

    @Override
    TranslationLattice getChunkLattice();

    @Override
    default boolean isReachingNeighborTwice() {
        return getChunkLattice().getShortestShift() <= WIDEST_NEIGHBOR_GAP_CHUNKS;
    }

    int chunkOvershoot(ChunkPos pos);

    DeckTransformation deckTransformation(ChunkPos chunk, ChunkPos copy);

    @Override
    default DeckTransformation deckTransformationFrom(ChunkPos ref, ChunkPos chunk) {
        return deckTransformation(chunk, fold(chunk));
    }

    @Override
    default DeckTransformation nearestCopyTransformation(ChunkPos ref, ChunkPos target) {
        return deckTransformation(target, nearestCopy(ref, target));
    }

    @Override
    default boolean isLooped(Direction.Axis axis) {
        return axis != Direction.Axis.Y && getBounds().getAxis(axis) instanceof AxisBounds.Looped;
    }

    @Override
    default int getMinChunk(Direction.Axis axis) {
        return looped(axis).minChunk();
    }

    @Override
    default int getWidthChunks(Direction.Axis axis) {
        return looped(axis).getWidthChunks();
    }

    @Override
    default int getMinBlock(Direction.Axis axis) {
        return looped(axis).getMinBlock();
    }

    @Override
    default int getMaxBlock(Direction.Axis axis) {
        return looped(axis).getMaxBlock();
    }

    @Override
    default int getWidthBlocks(Direction.Axis axis) {
        return getWidthChunks(axis) * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    }

    private AxisBounds.Looped looped(Direction.Axis axis) {
        if (isLooped(axis) && getBounds().getAxis(axis) instanceof AxisBounds.Looped looped) {
            return looped;
        }

        throw new IllegalArgumentException("Axis " + axis + " does not loop, check isLooped(axis) first");
    }
}
