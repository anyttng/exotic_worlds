package com.exoticworlds.compat.ftbxaerocompat.legacy.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold;
import com.exoticworlds.compat.ftbchunks.FtbChunksInjectionTargets;
import com.exoticworlds.compat.ftbxaerocompat.FtbXaeroFold;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import dev.ftb.mods.ftblibrary.math.XZ;

@Mixin(targets = "dev.satherov.ftbxaerocompat.ClaimsHighlighter", remap = false)
public abstract class ClaimsHighlighterMixin {
    @WrapOperation(method = "getChunk",
            at = @At(value = "INVOKE", target = FtbChunksInjectionTargets.XZ_REGION_FROM_CHUNK))
    private static XZ exotic_worlds$foldRegionKey(int chunkX, int chunkZ, Operation<XZ> original) {
        XZ chunk = FtbChunksFold.chunkOf(chunkX, chunkZ);
        return original.call(chunk.x(), chunk.z());
    }

    @WrapOperation(method = "getChunk",
            at = @At(value = "INVOKE", target = FtbChunksInjectionTargets.XZ_OF))
    private static XZ exotic_worlds$foldChunkKey(int chunkX, int chunkZ, Operation<XZ> original) {
        ChunkPos folded = FtbChunksFold.foldedChunkPos(new ChunkPos(chunkX, chunkZ));
        return original.call(folded.x, folded.z);
    }

    @ModifyReturnValue(method = "regionHasHighlights", at = @At("RETURN"))
    private boolean exotic_worlds$foldRegionHighlights(boolean original, ResourceKey<Level> key, int regionX, int regionZ) {
        return original || FtbXaeroFold.hasStoredClaims(regionX, regionZ);
    }
}
