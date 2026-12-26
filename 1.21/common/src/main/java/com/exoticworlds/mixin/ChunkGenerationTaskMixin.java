package com.exoticworlds.mixin;

import java.util.concurrent.CompletableFuture;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import org.slf4j.Logger;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.LevelHolder;
import com.exoticworlds.accessors.SeamDriveScheduler;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.logging.LogUtils;

import net.minecraft.server.level.ChunkGenerationTask;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.GeneratingChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;

@Mixin(ChunkGenerationTask.class)
public class ChunkGenerationTaskMixin {
    @WrapOperation(
            method = "create",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.STATIC_CACHE_2D_CREATE))
    private static StaticCache2D<GenerationChunkHolder> exotic_worlds$foldSeamSlots(
            int centerX,
            int centerZ,
            int rangeChunks,
            StaticCache2D.Initializer<GenerationChunkHolder> initializer,
            Operation<StaticCache2D<GenerationChunkHolder>> original,
            @Local(argsOnly = true) GeneratingChunkMap chunkMap) {
        if (!(chunkMap instanceof ChunkMap map)) {
            return original.call(centerX, centerZ, rangeChunks, initializer);
        }

        ServerLevel level = ((LevelHolder) (Object) map).exotic_worlds$getLevel();
        WorldFold fold = WorldLoopAttachments.getWrappedFold(level);
        if (fold == null) {
            return original.call(centerX, centerZ, rangeChunks, initializer);
        }

        String levelName = level.dimension().location().toString();
        StaticCache2D.Initializer<GenerationChunkHolder> folding = (slotX, slotZ) -> exotic_worlds$slotFor(
                map, fold, levelName, initializer, centerX, centerZ, slotX, slotZ);
        return original.call(centerX, centerZ, rangeChunks, folding);
    }

    @Shadow
    @Final
    private ChunkPos pos;

    @Shadow
    private int getRadiusForLayer(ChunkStatus status, boolean needsGeneration) {
        throw new AssertionError();
    }

    @WrapOperation(
            method = "scheduleChunkInLayer",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/GenerationChunkHolder;applyStep(Lnet/minecraft/world/level/chunk/status/ChunkStep;Lnet/minecraft/server/level/GeneratingChunkMap;Lnet/minecraft/util/StaticCache2D;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<ChunkResult<ChunkAccess>> exotic_worlds$stepOnlyInsideTheLayer(
            GenerationChunkHolder holder,
            ChunkStep step,
            GeneratingChunkMap chunkMap,
            StaticCache2D<GenerationChunkHolder> cache,
            Operation<CompletableFuture<ChunkResult<ChunkAccess>>> original,
            @Local(argsOnly = true) ChunkStatus status,
            @Local(argsOnly = true) boolean needsGeneration) {
        if (!(chunkMap instanceof ChunkMap map)
                || this.pos.getChessboardDistance(holder.getPos()) <= this.getRadiusForLayer(status, needsGeneration)) {
            return original.call(holder, step, chunkMap, cache);
        }

        ((SeamDriveScheduler) (Object) map).exotic_worlds$requestDrive(holder, step.targetStatus());
        return ((GenerationChunkHolderAccessor) holder).exotic_worlds$getOrCreateFuture(step.targetStatus());
    }

    @Unique
    private static final Logger exotic_worlds$LOGGER = LogUtils.getLogger();

    @Unique
    private static GenerationChunkHolder exotic_worlds$slotFor(
            ChunkMap map,
            WorldFold fold,
            String levelName,
            StaticCache2D.Initializer<GenerationChunkHolder> initializer,
            int centerX,
            int centerZ,
            int slotX,
            int slotZ) {
        if (slotX == centerX && slotZ == centerZ) {
            return initializer.get(slotX, slotZ);
        }

        ChunkPos slot = new ChunkPos(slotX, slotZ);
        if (!fold.isOver(slot)) {
            return initializer.get(slotX, slotZ);
        }

        long wrapped = fold.foldChunkKeyFrom(ChunkPos.asLong(centerX, centerZ), ChunkPos.asLong(slotX, slotZ));
        int wrappedX = ChunkPos.getX(wrapped);
        int wrappedZ = ChunkPos.getZ(wrapped);

        if (map.getUpdatingChunkIfPresent(wrapped) == null) {
            exotic_worlds$LOGGER.warn(
                    "missing_folded_holder level={} slot_x={} slot_z={} wrapped_x={} wrapped_z={} center_x={} center_z={}",
                    levelName, slotX, slotZ, wrappedX, wrappedZ, centerX, centerZ);
            return initializer.get(slotX, slotZ);
        }

        return initializer.get(wrappedX, wrappedZ);
    }
}
