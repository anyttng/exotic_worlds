package com.exoticworlds.core.fold.loop;

import java.util.List;

import com.exoticworlds.core.ForeignFrame;
import com.exoticworlds.core.ForeignFrameFold;
import com.exoticworlds.core.fold.ForeignFrameDomain;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.world.CoordinateConstants;

import net.minecraft.core.Direction;

public final class ForeignFrameLoopFold extends WorldLoopFold implements ForeignFrameFold {
    public ForeignFrameLoopFold(WorldLoopFold bare, List<ForeignFrame> frames) {
        super(bare.getBounds(), bare.getOptions(),
                framed(bare.getBlockLattice(), frames, CoordinateConstants.CHUNK_WIDTH_BLOCKS),
                framed(bare.getChunkLattice(), frames, 1));
    }

    private static TranslationLattice framed(TranslationLattice bare, List<ForeignFrame> frames, int unit) {
        return TranslationLattice.unskewed(
                ForeignFrameDomain.of(bare.getX(), frames, Direction.Axis.X, unit),
                ForeignFrameDomain.of(bare.getZ(), frames, Direction.Axis.Z, unit));
    }

    @Override
    public boolean isForeignBlock(Direction.Axis axis, double blockCoord) {
        return ForeignFrameDomain.isForeign(getBlockLattice().getAxis(axis), blockCoord);
    }

    @Override
    public boolean isMeetingForeignBlocks(Direction.Axis axis, double fromBlock, double toBlock) {
        return ForeignFrameDomain.isMeetingForeign(getBlockLattice().getAxis(axis), fromBlock, toBlock);
    }

    @Override
    public boolean isForeignChunk(Direction.Axis axis, int chunkCoord) {
        return ForeignFrameDomain.isForeign(getChunkLattice().getAxis(axis), chunkCoord);
    }
}
