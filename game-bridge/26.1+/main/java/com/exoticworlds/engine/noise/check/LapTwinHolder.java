package com.exoticworlds.engine.noise.check;

import java.util.concurrent.CompletableFuture;

import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

final class LapTwinHolder extends GenerationChunkHolder {
    private static final int TICKET_LEVEL = ChunkLevel.byStatus(ChunkStatus.FEATURES);

    private final ChunkAccess chunk;

    private LapTwinHolder(ChunkAccess chunk) {
        super(chunk.getPos());
        this.chunk = chunk;
    }

    static StaticCache2D<GenerationChunkHolder> holdersOf(ChunkAccess[] chunks) {
        ChunkPos center = LapTwinGrid.centerOf(chunks).getPos();
        return StaticCache2D.create(center.x(), center.z(), LapTwinGrid.REACH_CHUNKS,
                (chunkX, chunkZ) -> new LapTwinHolder(
                        chunks[LapTwinGrid.indexOf(chunkX - center.x(), chunkZ - center.z())]));
    }

    @Override
    public ChunkAccess getChunkIfPresentUnchecked(ChunkStatus status) {
        return this.chunk;
    }

    @Override
    protected void addSaveDependency(CompletableFuture<?> sync) {
    }

    @Override
    public int getTicketLevel() {
        return TICKET_LEVEL;
    }

    @Override
    public int getQueueLevel() {
        return TICKET_LEVEL;
    }
}
