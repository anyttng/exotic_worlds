package com.exoticworlds.shape.feature.floatingcrumbs;

import java.util.concurrent.Executor;
import java.util.function.IntPredicate;

import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class UnsavedChunks {
    public static void markWhere(GenerationChunkHolder[] holders, IntPredicate isRead, Executor mainThread) {
        for (int index = 0; index < holders.length; index++) {
            ChunkAccess latest = holders[index].getLatestChunk();
            if (isRead.test(index) && latest != null) {
                latest.setUnsaved(true);
            }
        }
    }

    private UnsavedChunks() {
    }
}
