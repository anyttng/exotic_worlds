package com.exoticworlds.compat.jmi;

import java.util.Collection;

import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.ftbchunks.FtbChunksCopies;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ChunkPos;

public final class JmiFold {
    public static ChunkPos foldChunk(ChunkPos chunk) {
        return FtbChunksFold.foldedChunkPos(chunk);
    }

    public static ChunkPos seatNearPlayer(ChunkPos folded) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return folded;
        }

        return FtbChunksCopies.nearestChunk(foldChunk(player.chunkPosition()), folded);
    }

    public static Collection<ChunkPos> outlineOf(Collection<ChunkPos> area, Collection<ChunkPos> seated) {
        return ClientFolds.getCurrent() == null ? area : seated;
    }

    private JmiFold() {
    }
}
