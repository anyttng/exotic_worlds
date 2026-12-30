package com.exoticworlds.engine.gen.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.noise.GenerationFoldContext;

import net.minecraft.world.level.ChunkPos;

public final class RingPositions {
    public static final int BIOME_SEARCH_RADIUS_BLOCKS = 112;

    public static final int RING_CHUNK_CENTER_BLOCKS = 8;

    public static Supplier<ChunkPos> searchOnTheWorld(WorldFold fold, int ringIndex, ChunkPos ringChunk,
            Supplier<ChunkPos> search) {
        if (!ShapeMechanics.of(fold).getRingPlacement().isSearchable(ringIndex, ringChunk)) {
            return () -> ringChunk;
        }

        return () -> searchAround(fold, ringChunk, search);
    }

    private static ChunkPos searchAround(WorldFold fold, ChunkPos asking, Supplier<ChunkPos> search) {
        try (GenerationFoldContext.Context.FoldScope scope = GenerationFoldContext.getContext().withFold(fold, asking)) {
            return search.get();
        }
    }

    public static List<ChunkPos> worldsShare(WorldFold fold, List<ChunkPos> positions,
            UnaryOperator<ChunkPos> searchAt) {
        List<ChunkPos> inBounds = new ArrayList<>(positions.size());
        for (ChunkPos position : positions) {
            if (!fold.isOver(position)) {
                inBounds.add(position);
            }
        }

        if (inBounds.size() == positions.size()) {
            return positions;
        }

        if (!inBounds.isEmpty()) {
            return List.copyOf(inBounds);
        }

        return List.of(ShapeMechanics.of(fold).getRingPlacement().placeFirst(positions.getFirst(),
                asking -> searchAround(fold, asking, () -> searchAt.apply(asking))));
    }

    private RingPositions() {
    }
}
