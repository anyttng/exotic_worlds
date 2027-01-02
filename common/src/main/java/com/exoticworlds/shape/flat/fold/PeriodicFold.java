package com.exoticworlds.shape.flat.fold;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.transform.AxisExtent;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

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

    WorldLoopBounds getBounds();

    // mc/26.3: Map Frontiers reads a period through it, up to this line.
    boolean isDecomposedPerAxis();

    TranslationLattice getBlockLattice();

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

    default boolean isLooped(Direction.Axis axis) {
        return axis != Direction.Axis.Y && getBounds().getAxis(axis) instanceof AxisBounds.Looped;
    }

    default int getMinChunk(Direction.Axis axis) {
        return looped(axis).minChunk();
    }

    default int getWidthChunks(Direction.Axis axis) {
        return looped(axis).getWidthChunks();
    }

    default int getMinBlock(Direction.Axis axis) {
        return looped(axis).getMinBlock();
    }

    default int getMaxBlock(Direction.Axis axis) {
        return looped(axis).getMaxBlock();
    }

    default int getWidthBlocks(Direction.Axis axis) {
        return getWidthChunks(axis) * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    }

    @Override
    default @Nullable AxisExtent getExtentBlocks(Direction.Axis axis) {
        WrapDomain domain = getBlockLattice().getAxis(axis);
        return domain.isLooped() ? new AxisExtent(domain.lowerBound, domain.upperBound - 1) : null;
    }

    private AxisBounds.Looped looped(Direction.Axis axis) {
        if (isLooped(axis) && getBounds().getAxis(axis) instanceof AxisBounds.Looped looped) {
            return looped;
        }

        throw new IllegalArgumentException("Axis " + axis + " does not loop, check isLooped(axis) first");
    }
}
