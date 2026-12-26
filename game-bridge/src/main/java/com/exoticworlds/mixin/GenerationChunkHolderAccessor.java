package com.exoticworlds.mixin;

import java.util.concurrent.CompletableFuture;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

@Mixin(GenerationChunkHolder.class)
public interface GenerationChunkHolderAccessor {
    @Invoker("getOrCreateFuture")
    CompletableFuture<ChunkResult<ChunkAccess>> exotic_worlds$getOrCreateFuture(ChunkStatus status);
}
