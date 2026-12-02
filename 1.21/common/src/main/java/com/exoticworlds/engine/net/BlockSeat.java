package com.exoticworlds.engine.net;

import com.exoticworlds.core.fold.FoldOrientation;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

record BlockSeat(BlockPos pos, FoldOrientation orientation) {
    static BlockSeat of(TranslationContext context, BlockPos pos, ChunkTraffic traffic) {
        WorldFold fold = context.fold();
        ChunkPos serverChunk = new ChunkPos(pos);
        ChunkPos clientChunk = context.toClient(serverChunk, traffic);
        FoldOrientation getOrientation = fold.isPreservingLocalIndices()
                ? FoldOrientation.IDENTITY
                : fold.deckTransformation(serverChunk, clientChunk).getOrientation();
        return new BlockSeat(fold.reseat(pos, clientChunk), getOrientation);
    }
}
