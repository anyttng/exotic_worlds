package com.exoticworlds.engine.seam;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.ChunkResender;
import com.exoticworlds.accessors.TrackedEntityRefresher;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class SeamTeleport {
    public record Dropped(boolean isWholeView, List<ChunkPos> flipped) {
    }

    public static Vec3 destination(ServerPlayer player, double x, double y, double z) {
        return destination(WorldLoopAttachments.getFold(player.level()), new Vec3(x, y, z));
    }

    static Vec3 destination(WorldFold fold, Vec3 destination) {
        return fold.fold(destination);
    }

    public static @Nullable Dropped dropBefore(ServerPlayer player, double destinationX, double destinationZ) {
        ChunkResender resender = getChunkResender(player);
        if (resender == null) {
            return null;
        }

        ClientPosition mirror = ClientPosition.of(player);
        if (!mirror.isForDimension(player.level().dimension())) {
            resender.exotic_worlds$dropTrackedChunks(player);
            return new Dropped(true, List.of());
        }

        WorldFold fold = WorldLoopAttachments.getFold(player.level());
        if (!fold.isPreservingLocalIndices()) {
            return new Dropped(false, List.of());
        }

        Vec3 clientDestination = mirror.destinationOf(fold, new Vec3(destinationX, 0.0, destinationZ), Set.of());
        ChunkPos toAnchor = new ChunkPos(
                SectionPos.blockToSectionCoord(clientDestination.x),
                SectionPos.blockToSectionCoord(clientDestination.z));
        List<ChunkPos> flipped = mirror.chunksChangingSeats(fold, mirror.getSeatChunk(), toAnchor,
                player.getChunkTrackingView());
        if (!flipped.isEmpty()) {
            resender.exotic_worlds$dropChunks(player, flipped);
        }
        return new Dropped(false, flipped);
    }

    public static void resendAfter(ServerPlayer player, @Nullable Dropped dropped) {
        ChunkResender resender = getChunkResender(player);
        if (resender == null) {
            return;
        }

        if (dropped != null && dropped.isWholeView()) {
            resender.exotic_worlds$resendTrackedChunks(player);
        } else if (dropped != null && !dropped.flipped().isEmpty()) {
            resender.exotic_worlds$resendChunks(player, dropped.flipped());
        }

        ((TrackedEntityRefresher) (Object) player.serverLevel().getChunkSource().chunkMap)
                .exotic_worlds$refreshTrackedEntities(player);
    }

    private static @Nullable ChunkResender getChunkResender(ServerPlayer player) {
        if (WorldLoopAttachments.getWrappedFold(player.level()) == null) {
            return null;
        }

        return (ChunkResender) (Object) player.serverLevel().getChunkSource().chunkMap;
    }

    private SeamTeleport() {
    }
}
