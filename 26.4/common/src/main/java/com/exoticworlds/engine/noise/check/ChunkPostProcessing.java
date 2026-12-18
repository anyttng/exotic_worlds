package com.exoticworlds.engine.noise.check;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;

final class ChunkPostProcessing {
    static void markPos(ChunkAccess chunk, BlockPos pos) {
        chunk.markPosForPostProcessing(pos);
    }

    private ChunkPostProcessing() {
    }
}
