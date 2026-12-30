package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.accessors.SeamDriveScheduler;
import com.exoticworlds.accessors.StepWindow;
import com.exoticworlds.core.world.ChunkPositions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.GeneratingChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;

@Mixin(GenerationChunkHolder.class)
public abstract class GenerationChunkHolderMixin {
    @Shadow
    public abstract ChunkPos getPos();

    @WrapOperation(
            method = "applyStep",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/GenerationChunkHolder;acquireStatusBump(Lnet/minecraft/world/level/chunk/status/ChunkStatus;)Z"))
    private boolean exotic_worlds$stepOnlyInsideTheWindow(
            GenerationChunkHolder holder,
            ChunkStatus status,
            Operation<Boolean> original,
            @Local(argsOnly = true) StaticCache2D<GenerationChunkHolder> cache,
            @Local(argsOnly = true) GeneratingChunkMap chunkMap) {
        ChunkPos pos = this.getPos();
        if (((StepWindow) cache).exotic_worlds$isStepAllowed(ChunkPositions.getX(pos), ChunkPositions.getZ(pos))
                || !(chunkMap instanceof ChunkMap map)) {
            return original.call(holder, status);
        }

        ((SeamDriveScheduler) (Object) map).exotic_worlds$requestDrive(holder, status);
        return false;
    }
}
