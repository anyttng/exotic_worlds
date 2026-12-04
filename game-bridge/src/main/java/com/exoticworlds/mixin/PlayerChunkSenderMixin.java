package com.exoticworlds.mixin;

import java.util.Comparator;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.LevelHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.world.ChunkPositions;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(PlayerChunkSender.class)
public class PlayerChunkSenderMixin {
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
