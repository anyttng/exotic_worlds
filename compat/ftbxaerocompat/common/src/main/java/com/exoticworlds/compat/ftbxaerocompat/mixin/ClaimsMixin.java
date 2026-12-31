package com.exoticworlds.compat.ftbxaerocompat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold;
import com.exoticworlds.compat.ftbchunks.FtbChunksInjectionTargets;
import com.exoticworlds.compat.ftbxaerocompat.FtbXaeroFold;

import dev.ftb.mods.ftblibrary.math.XZ;

@Mixin(targets = "dev.satherov.ftbxaerocompat.Claims", remap = false)
public abstract class ClaimsMixin {
    @WrapOperation(method = "getChunk",
            at = {@At(value = "INVOKE", target = FtbChunksInjectionTargets.XZ_REGION_FROM_CHUNK),
                    @At(value = "INVOKE", target = FtbChunksInjectionTargets.XZ_OF)},
            require = 2)
    private static XZ exotic_worlds$foldChunkKeys(int chunkX, int chunkZ, Operation<XZ> original) {
        XZ chunk = FtbChunksFold.chunkOf(chunkX, chunkZ);
        return original.call(chunk.x(), chunk.z());
    }

    @ModifyReturnValue(method = "hasRegion", at = @At("RETURN"))
    private static boolean exotic_worlds$foldRegion(boolean original, int regionX, int regionZ) {
        return original || FtbXaeroFold.hasStoredClaims(regionX, regionZ);
    }
}
