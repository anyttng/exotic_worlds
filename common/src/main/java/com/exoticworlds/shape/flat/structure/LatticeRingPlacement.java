package com.exoticworlds.shape.flat.structure;

import java.util.function.UnaryOperator;

import com.exoticworlds.engine.gen.structure.RingPositions;
import com.exoticworlds.engine.mechanics.RingPlacement;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

public record LatticeRingPlacement(PeriodicFold fold) implements RingPlacement {
    private static final int BIOME_SEARCH_REACH_CHUNKS =
            SectionPos.blockToSectionCoord(RingPositions.BIOME_SEARCH_RADIUS_BLOCKS);

    @Override
    public boolean isSearchable(int ringIndex, ChunkPos ringChunk) {
        return ringIndex == 0 || this.fold.chunkOvershoot(ringChunk) <= BIOME_SEARCH_REACH_CHUNKS;
    }

    @Override
    public ChunkPos placeFirst(ChunkPos first, UnaryOperator<ChunkPos> searchAt) {
        return this.fold.fold(first);
    }
}
