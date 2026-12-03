package com.exoticworlds.compat.simpleclouds.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;

@Mixin(targets = "dev.nonamecrackers2.simpleclouds.common.event.TickChunks", remap = false)
public class TickChunksMixin {
    @WrapMethod(method = "rainAndSnowVanillaCompatibility")
    private static void exotic_worlds$bindPrecipitationFold(ServerLevel level, ChunkAccess chunk,
            Operation<Void> original) {
        WorldFold fold = WorldLoopAttachments.getNoiseFold(level);
        try (GenerationFoldContext.Context.FoldScope scope = GenerationFoldContext.getContext().withFold(fold)) {
            original.call(level, chunk);
        }
    }
}
