package com.exoticworlds.engine.net;

import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.FoldOrientation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

record BlockSeat(BlockPos pos, FoldOrientation orientation) {
    static BlockSeat of(TranslationContext context, BlockPos pos, ChunkTraffic traffic) {
        DeckTransformation move = context.toClientMove(new ChunkPos(pos), traffic);
        return new BlockSeat(move.apply(pos), move.getOrientation());
    }
}
