package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.exoticworlds.accessors.ChunkResender;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.ClientPosition.BorderCenter;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetBorderCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.storage.LevelData;

public final class ClientAnchorSync {
    public static void refresh(ServerPlayer player) {
        ServerLevel level = player.level();
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null) {
            return;
        }

        ClientPosition clientPosition = ClientPosition.of(player);
        if (!clientPosition.isForDimension(level.dimension())) {
            return;
        }

        clientPosition.followCamera(player);
        clientPosition.dropLeftCamera();
        refreshSpawn(player, level, fold, clientPosition);
        refreshBorderCenter(player, level, fold, clientPosition);
        refreshCacheCenter(player, fold, clientPosition);
    }

    private static void refreshSpawn(ServerPlayer player, ServerLevel level, WorldFold fold,
            ClientPosition clientPosition) {
        LevelData.RespawnData respawnData = level.getRespawnData();
        if (!respawnData.dimension().equals(level.dimension())) {
            return;
        }

        BlockPos held = clientPosition.getHeldSpawn();
        BlockPos spawnPos = respawnData.pos();
        BlockPos want = TranslationContext.nearestCopy(fold, clientPosition, spawnPos);
        if (Objects.equals(want, held)) {
            return;
        }

        player.connection.send(new ClientboundSetDefaultSpawnPositionPacket(respawnData));
    }

    private static void refreshBorderCenter(ServerPlayer player, ServerLevel level, WorldFold fold,
            ClientPosition clientPosition) {
        WorldBorder border = level.getWorldBorder();
        BorderCenter held = clientPosition.getHeldBorderCenter();
        BorderCenter want = ClientboundPacketRewriters.nearestCopyCenter(fold, clientPosition,
                new BorderCenter(border.getCenterX(), border.getCenterZ()));
        if (want.equals(held)) {
            return;
        }

        player.connection.send(new ClientboundSetBorderCenterPacket(border));
    }

    private static void refreshCacheCenter(ServerPlayer player, WorldFold fold, ClientPosition clientPosition) {
        ChunkPos held = clientPosition.getHeldCacheCenter();
        if (held == null || !(player.getChunkTrackingView() instanceof ChunkTrackingView.Positioned view)) {
            return;
        }

        ChunkPos want = TranslationContext.nearestCopy(fold, clientPosition, view.center());
        if (want.equals(held)) {
            return;
        }

        List<ChunkPos> reseated = dropBeforeCacheCenter(player, view, view);
        player.connection.send(new ClientboundSetChunkCacheCenterPacket(view.center().x(), view.center().z()));
        resendAfterCacheCenter(player, reseated);
    }

    public static List<ChunkPos> dropBeforeCacheCenter(ServerPlayer player, ChunkTrackingView held,
            ChunkTrackingView.Positioned next) {
        ServerLevel level = player.level();
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        ClientPosition clientPosition = ClientPosition.of(player);
        if (fold == null || fold.isPreservingLocalIndices() || !clientPosition.isForDimension(level.dimension())) {
            return List.of();
        }

        clientPosition.followCamera(player);
        ChunkPos heldCenter = clientPosition.getHeldCacheCenter();
        if (heldCenter == null) {
            return List.of();
        }

        ChunkPos nextCenter = TranslationContext.nearestCopy(fold, clientPosition, next.center());
        List<ChunkPos> reseated = new ArrayList<>();
        for (ChunkPos changing : clientPosition.chunksChangingSeats(fold, heldCenter, nextCenter, held)) {
            if (next.contains(changing)) {
                reseated.add(changing);
            }
        }

        if (!reseated.isEmpty()) {
            resenderOf(level).exotic_worlds$dropChunks(player, reseated);
        }
        return reseated;
    }

    public static void resendAfterCacheCenter(ServerPlayer player, List<ChunkPos> reseated) {
        if (!reseated.isEmpty()) {
            resenderOf(player.level()).exotic_worlds$resendChunks(player, reseated);
        }
    }

    private static ChunkResender resenderOf(ServerLevel level) {
        return (ChunkResender) (Object) level.getChunkSource().chunkMap;
    }

    private ClientAnchorSync() {
    }
}
