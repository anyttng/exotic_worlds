package com.exoticworlds.engine.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class HeldChunks {
    public static @Nullable LevelChunk heldAt(ClientLevel level, ChunkPos clientChunk) {
        LevelChunk chunk = level.getChunkSource().getChunk(
                ChunkPositions.getX(clientChunk), ChunkPositions.getZ(clientChunk), ChunkStatus.FULL, false);
        return chunk != null && chunk.getPos().equals(clientChunk) ? chunk : null;
    }

    public static LongList seatsOfAbsentNeighbor(int chunkX, int chunkZ, int neighborX, int neighborZ) {
        ClientLevel level = Minecraft.getInstance().level;
        WorldFold fold = ClientFrame.getFold();
        if (level == null || fold == null || fold.getCuboidAtlas() == null
                || heldAt(level, new ChunkPos(neighborX, neighborZ)) != null) {
            return LongLists.EMPTY_LIST;
        }

        ChunkPos chunk = new ChunkPos(chunkX, chunkZ);
        LevelChunk held = heldAt(level, chunk);
        if (held == null) {
            return LongLists.EMPTY_LIST;
        }

        return HeldChunkSeats.client().seatsOfNeighbor(level, fold, held, chunk,
                neighborX - chunkX, neighborZ - chunkZ);
    }

    private HeldChunks() {
    }
}
