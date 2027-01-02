package com.exoticworlds.shape.feature.floatingcrumbs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.IntPredicate;

import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.world.level.chunk.ChunkAccess;

public final class UnsavedChunks {
    public static void markWhere(GenerationChunkHolder[] holders, IntPredicate isRead, Executor mainThread) {
        List<GenerationChunkHolder> read = new ArrayList<>(holders.length);
        for (int index = 0; index < holders.length; index++) {
            if (isRead.test(index)) {
                read.add(holders[index]);
            }
        }

        if (!read.isEmpty()) {
            // A LevelChunk's markUnsaved reaches ChunkMap.setChunkUnsaved, whose set only the server thread may touch.
            mainThread.execute(() -> mark(read));
        }
    }

    private static void mark(List<GenerationChunkHolder> holders) {
        for (GenerationChunkHolder holder : holders) {
            ChunkAccess latest = holder.getLatestChunk();
            if (latest != null) {
                latest.markUnsaved();
            }
        }
    }

    private UnsavedChunks() {
    }
}
