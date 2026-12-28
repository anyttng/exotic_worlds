package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.ClientSeats;

import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class SeatSync {
    public static void reseat(ServerPlayer player, ChunkTrackingView next) {
        Level level = player.level();
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null || fold.isPreservingLocalIndices()) {
            return;
        }

        ClientPosition clientPosition = ClientPosition.of(player);
        if (!clientPosition.isForDimension(level.dimension())) {
            return;
        }

        clientPosition.followCamera(player);
        ClientSeats seats = clientPosition.getSeats();
        seats.reseat(clientPosition, fold, aroundOf(clientPosition, fold, next)).forEach((chunk, leaving) -> {
            if (player.isAlive()) {
                ClientboundForgetLevelChunkPacket forget = new ClientboundForgetLevelChunkPacket(chunk);
                seats.address(forget, leaving);
                player.connection.send(forget);
            }
        });
    }

    static ClientSeats.Around aroundOf(ClientPosition clientPosition, WorldFold fold, ChunkTrackingView next) {
        return next instanceof ChunkTrackingView.Positioned view
                ? aroundOf(clientPosition, fold, view.center(), view.viewDistance(), next)
                : new ClientSeats.Around(clientPosition.getAnchorChunk(), 0, next, null, List.of());
    }

    static ClientSeats.Around aroundOf(ClientPosition clientPosition, WorldFold fold, ChunkPos center,
            int viewDistanceChunks, ChunkTrackingView view) {
        return new ClientSeats.Around(TranslationContext.nearestCopy(fold, clientPosition, center),
                TranslationContext.viewReachChunks(viewDistanceChunks), view, clientPosition.getCameraChunk(),
                clientPosition.getHeldAreas());
    }

    public static boolean hasWaiting(ServerPlayer player) {
        return ClientPosition.of(player).getSeats().hasWaiting();
    }

    public static void addressToMissing(ServerPlayer player, ChunkPos chunk, Object packet) {
        ClientPosition.of(player).getSeats().addressToMissing(packet, chunk);
    }

    public static List<LevelChunk> getReadyWaiting(ServerPlayer player, ChunkMap chunkMap) {
        List<LevelChunk> ready = new ArrayList<>();
        for (ChunkPos pos : ClientPosition.of(player).getSeats().getWaiting()) {
            long key = ChunkPositions.pack(pos);
            LevelChunk chunk = player.connection.chunkSender.isPending(key) ? null : chunkMap.getChunkToSend(key);
            if (chunk != null) {
                ready.add(chunk);
            }
        }

        return ready;
    }

    public static int countAmongNearest(int quota, int[] distances, int[] otherDistances) {
        int[] own = distances.clone();
        int[] other = otherDistances.clone();
        Arrays.sort(own);
        Arrays.sort(other);
        int ownTaken = 0;
        int otherTaken = 0;
        while (ownTaken + otherTaken < quota && ownTaken < own.length) {
            if (otherTaken < other.length && other[otherTaken] < own[ownTaken]) {
                otherTaken++;
            } else {
                ownTaken++;
            }
        }

        return ownTaken;
    }

    private SeatSync() {
    }
}
