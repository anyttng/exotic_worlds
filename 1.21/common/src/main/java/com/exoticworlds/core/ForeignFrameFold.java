package com.exoticworlds.core;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;

public interface ForeignFrameFold extends WorldFold {
    boolean isForeignBlock(Direction.Axis axis, double blockCoord);

    boolean isMeetingForeignBlocks(Direction.Axis axis, double fromBlock, double toBlock);

    boolean isForeignChunk(Direction.Axis axis, int chunkCoord);
}
