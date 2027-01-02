package com.exoticworlds.accessors;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.world.level.ChunkPos;

public interface SeatedChunk {
    default @Nullable ChunkPos exotic_worlds$getCanonicalChunk() {
        return null;
    }

    default FoldOrientation exotic_worlds$getToCanonical() {
        return FoldOrientation.IDENTITY;
    }

    default void exotic_worlds$setSeat(ChunkPos canonical, FoldOrientation toCanonical) {
    }
}
