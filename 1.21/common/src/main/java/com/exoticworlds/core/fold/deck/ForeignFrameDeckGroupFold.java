package com.exoticworlds.core.fold.deck;

import java.util.List;

import com.exoticworlds.core.ForeignFrame;
import com.exoticworlds.core.ForeignFrameFold;
import com.exoticworlds.core.fold.ForeignFrameDomain;
import com.exoticworlds.core.world.CoordinateConstants;

import net.minecraft.core.Direction;

public final class ForeignFrameDeckGroupFold extends DeckGroupFold implements ForeignFrameFold {
    private final ForeignFrameLattice blocks;

    private final ForeignFrameLattice chunks;

    public ForeignFrameDeckGroupFold(DeckGroupFold bare, List<ForeignFrame> frames) {
        this(bare, new ForeignFrameLattice(bare.getShape(), frames, CoordinateConstants.CHUNK_WIDTH_BLOCKS),
                new ForeignFrameLattice(bare.getShape(), frames, 1));
    }

    private ForeignFrameDeckGroupFold(DeckGroupFold bare, ForeignFrameLattice blocks, ForeignFrameLattice chunks) {
        super(bare.getShape(), bare.getOptions(), blocks, chunks);
        this.blocks = blocks;
        this.chunks = chunks;
    }

    @Override
    public boolean isForeignBlock(Direction.Axis axis, double blockCoord) {
        return ForeignFrameDomain.isForeign(this.blocks.getAxis(axis), blockCoord);
    }

    @Override
    public boolean isMeetingForeignBlocks(Direction.Axis axis, double fromBlock, double toBlock) {
        return ForeignFrameDomain.isMeetingForeign(this.blocks.getAxis(axis), fromBlock, toBlock);
    }

    @Override
    public boolean isForeignChunk(Direction.Axis axis, int chunkCoord) {
        return ForeignFrameDomain.isForeign(this.chunks.getAxis(axis), chunkCoord);
    }
}
