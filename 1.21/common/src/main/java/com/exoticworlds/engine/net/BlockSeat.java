package com.exoticworlds.engine.net;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

record BlockSeat(BlockPos pos, FoldOrientation orientation) {
    static BlockSeat of(TranslationContext context, BlockPos pos, ChunkTraffic traffic) {
        if (context.fold().isPreservingLocalIndices()) {
            return new BlockSeat(context.toClient(pos, traffic), FoldOrientation.IDENTITY);
        }

        DeckTransformation move = context.toClientMove(new ChunkPos(pos), traffic);
        return new BlockSeat(move.apply(pos), move.getOrientation());
    }
}
