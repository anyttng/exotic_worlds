package com.exoticworlds.mixin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.LevelHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.net.SeatSync;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import it.unimi.dsi.fastutil.longs.LongSet;

import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(PlayerChunkSender.class)
public class PlayerChunkSenderMixin {
    @Shadow
    @Final
    private LongSet pendingChunks;

    @Shadow
    @Final
    private boolean memoryConnection;

    @Shadow
    private float batchQuota;

    @ModifyExpressionValue(
            method = "sendNextChunks",
            at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/LongSet;isEmpty()Z"))
    private boolean exotic_worlds$isNothingToSend(boolean isNothingPending,
            @Local(argsOnly = true) ServerPlayer player) {
        return isNothingPending && !SeatSync.hasWaiting(player);
    }

    @WrapOperation(
            method = "sendNextChunks",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/network/PlayerChunkSender;collectChunksToSend("
                            + "Lnet/minecraft/server/level/ChunkMap;Lnet/minecraft/world/level/ChunkPos;)Ljava/util/List;"))
    private List<LevelChunk> exotic_worlds$collectWaitingToo(PlayerChunkSender sender, ChunkMap chunkMap,
            ChunkPos playerPos, Operation<List<LevelChunk>> original, @Local(argsOnly = true) ServerPlayer player) {
        List<LevelChunk> waiting = SeatSync.getReadyWaiting(player, chunkMap);
        if (waiting.isEmpty()) {
            return original.call(sender, chunkMap, playerPos);
        }

        WorldFold fold = exotic_worlds$getFold(chunkMap);
        Comparator<LevelChunk> nearest = Comparator.comparingInt(
                chunk -> fold.sqrDistanceChunks(playerPos, chunk.getPos()));
        waiting.sort(nearest);
        float quota = this.batchQuota;
        int share = this.memoryConnection
                ? waiting.size()
                : exotic_worlds$waitingShare(fold, playerPos, waiting, Mth.floor(quota));
        List<LevelChunk> chunks = new ArrayList<>(waiting.subList(0, share));
        try {
            this.batchQuota = quota - share;
            chunks.addAll(original.call(sender, chunkMap, playerPos));
        } finally {
            this.batchQuota = quota;
        }

        chunks.sort(nearest);
        return chunks;
    }

    @Unique
    private int exotic_worlds$waitingShare(WorldFold fold, ChunkPos playerPos, List<LevelChunk> waiting, int quota) {
        return SeatSync.countAmongNearest(
                quota,
                waiting.stream().mapToInt(chunk -> fold.sqrDistanceChunks(playerPos, chunk.getPos())).toArray(),
                this.pendingChunks.longStream()
                        .mapToInt(pending -> fold.sqrDistanceChunks(playerPos, ChunkPositions.unpack(pending)))
                        .toArray());
    }

    @ModifyExpressionValue(
            method = "sendChunk",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/lighting/LevelLightEngine;"
                            + "Ljava/util/BitSet;Ljava/util/BitSet;)"
                            + "Lnet/minecraft/network/protocol/game/ClientboundLevelChunkWithLightPacket;"))
    private static ClientboundLevelChunkWithLightPacket exotic_worlds$addressToMissingSeats(
            ClientboundLevelChunkWithLightPacket packet, @Local(argsOnly = true) ServerGamePacketListenerImpl connection,
            @Local(argsOnly = true) LevelChunk chunk) {
        SeatSync.addressToMissing(connection.player, chunk.getPos(), packet);
        return packet;
    }

    @ModifyArg(
            method = "collectChunksToSend",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/google/common/collect/Comparators;least(ILjava/util/Comparator;)Ljava/util/stream/Collector;"),
            index = 1)
    private Comparator<Long> exotic_worlds$nearestPendingThroughSeam(Comparator<Long> original,
            @Local(argsOnly = true) ChunkMap chunkMap, @Local(argsOnly = true) ChunkPos playerPos) {
        WorldFold fold = exotic_worlds$getFold(chunkMap);
        if (!fold.isWrapped()) {
            return original;
        }

        return Comparator.comparingInt(pending -> fold.sqrDistanceChunks(playerPos, ChunkPositions.unpack(pending)));
    }

    @ModifyArg(
            method = "collectChunksToSend",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.STREAM_SORTED),
            index = 0)
    private Comparator<LevelChunk> exotic_worlds$nearestLoadedThroughSeam(Comparator<LevelChunk> original,
            @Local(argsOnly = true) ChunkMap chunkMap, @Local(argsOnly = true) ChunkPos playerPos) {
        WorldFold fold = exotic_worlds$getFold(chunkMap);
        if (!fold.isWrapped()) {
            return original;
        }

        return Comparator.comparingInt(chunk -> fold.sqrDistanceChunks(chunk.getPos(), playerPos));
    }

    @Unique
    private static WorldFold exotic_worlds$getFold(ChunkMap chunkMap) {
        return WorldLoopAttachments.getFold(((LevelHolder) chunkMap).exotic_worlds$getLevel());
    }
}
