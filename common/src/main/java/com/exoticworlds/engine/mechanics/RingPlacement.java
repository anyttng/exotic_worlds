package com.exoticworlds.engine.mechanics;

import java.util.function.UnaryOperator;

import net.minecraft.world.level.ChunkPos;

public interface RingPlacement {
    boolean isSearchable(int ringIndex, ChunkPos ringChunk);

    ChunkPos placeFirst(ChunkPos first, UnaryOperator<ChunkPos> searchAt);
}
