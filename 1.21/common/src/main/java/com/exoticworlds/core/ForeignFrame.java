package com.exoticworlds.core;

import com.exoticworlds.core.world.CoordinateConstants;

import net.minecraft.core.Direction;

public record ForeignFrame(ForeignSpan chunksX, ForeignSpan chunksZ) {
    public ForeignSpan getChunks(Direction.Axis axis) {
        return switch (axis) {
            case X -> this.chunksX;
            case Z -> this.chunksZ;
            case Y -> throw new IllegalArgumentException("A foreign frame carries no Y axis");
        };
    }

    public ForeignSpan getBlocks(Direction.Axis axis) {
        return getChunks(axis).scaled(CoordinateConstants.CHUNK_WIDTH_BLOCKS);
    }
}
