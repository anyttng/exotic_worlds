package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.compat.loconautics.LoconauticsInjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.spacing.GhostObstacles;
import com.simibubi.create.content.trains.graph.TrackNode;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.Vec3;

@Mixin(value = GhostObstacles.class, remap = false)
public abstract class GhostObstaclesMixin {
    @ModifyExpressionValue(method = {"isBlocked", "sampleEdge"},
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_CONTAINING))
    private static BlockPos exotic_worlds$cellInsideBounds(BlockPos cell,
            @Local(argsOnly = true) ServerLevel level) {
        return CreateSeamFold.canonical(level, cell);
    }

    @ModifyExpressionValue(method = "register",
            at = @At(value = "INVOKE",
                    target = "Lcom/simibubi/create/content/trains/graph/TrackNodeLocation;getLocation()"
                            + "Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 1))
    private static Vec3 exotic_worlds$endNearStart(Vec3 end, @Local(ordinal = 0) Vec3 start,
            @Local(argsOnly = true, ordinal = 0) TrackNode first) {
        return CreateSeamFold.nearestCopy(first.getLocation().getDimension(), start, end);
    }

    @ModifyExpressionValue(method = "register", at = @At(value = "INVOKE", target = InjectionTargets.CHUNK_POS_PACK))
    private static long exotic_worlds$registerInPhysicalChunk(long key,
            @Local(argsOnly = true, ordinal = 0) TrackNode first) {
        return CreateSeamFold.foldOf(null, first.getLocation().getDimension()).foldChunkKey(key);
    }

    @ModifyExpressionValue(method = "sampleEdge",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.TRACK_EDGE_GET_POSITION))
    private static Vec3 exotic_worlds$samplePointNearChunk(Vec3 point, @Local(argsOnly = true) ServerLevel level,
            @Local(argsOnly = true) ChunkAccess chunk) {
        return CreateSeamFold.nearestCopy(level, Vec3.atCenterOf(chunk.getPos().getMiddleBlockPosition(0)), point);
    }

    @ModifyExpressionValue(method = "chunkOf", at = @At(value = "INVOKE", target = InjectionTargets.CHUNK_POS_PACK))
    private static long exotic_worlds$queuedPhysicalChunk(long key, @Local(argsOnly = true) ServerLevel level) {
        return WorldLoopAttachments.getFold(level).foldChunkKey(key);
    }
}
