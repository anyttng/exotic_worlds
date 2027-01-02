package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.exoticworlds.compat.journeymap.ChunkImageTurn;
import com.exoticworlds.compat.journeymap.JourneyMapFold;
import com.exoticworlds.compat.journeymap.JourneyMapInjectionTargets;
import com.exoticworlds.core.fold.transform.FoldOrientation;

import journeymap.client.model.chunk.ChunkMD;
import journeymap.client.model.map.MapType;
import journeymap.client.model.region.RegionCoord;
import journeymap.client.texture.ComparableNativeImage;

@Mixin(targets = "journeymap.client.model.region.RegionImageSet", remap = false)
public abstract class RegionImageSetMixin {
    @WrapOperation(method = {"getChunkImage", "setChunkImage"},
            at = @At(value = "INVOKE", target = JourneyMapInjectionTargets.REGION_COORD_GET_X_OFFSET))
    private int exotic_worlds$xOffsetOfFoldedChunk(RegionCoord region, int chunkX, Operation<Integer> original,
            @Local(argsOnly = true) ChunkMD chunkMd) {
        return original.call(region, JourneyMapFold.chunkSeat(chunkMd).canonical().x());
    }

    @WrapOperation(method = {"getChunkImage", "setChunkImage"},
            at = @At(value = "INVOKE", target = JourneyMapInjectionTargets.REGION_COORD_GET_Z_OFFSET))
    private int exotic_worlds$zOffsetOfFoldedChunk(RegionCoord region, int chunkZ, Operation<Integer> original,
            @Local(argsOnly = true) ChunkMD chunkMd) {
        return original.call(region, JourneyMapFold.chunkSeat(chunkMd).canonical().z());
    }

    @ModifyReturnValue(method = "getChunkImage", at = @At("RETURN"))
    private ComparableNativeImage exotic_worlds$turnIntoTheClientFrame(ComparableNativeImage canonical,
            @Local(argsOnly = true) ChunkMD chunkMd) {
        FoldOrientation toCanonical = JourneyMapFold.chunkSeat(chunkMd).toCanonical();
        if (toCanonical.isIdentity()) {
            return canonical;
        }

        ComparableNativeImage client = ChunkImageTurn.toClient(canonical, toCanonical);
        canonical.close();
        return client;
    }

    @WrapMethod(method = "setChunkImage")
    private void exotic_worlds$turnBackOntoTheNet(ChunkMD chunkMd, MapType mapType, ComparableNativeImage chunkImage,
            Operation<Void> original) {
        FoldOrientation toCanonical = JourneyMapFold.chunkSeat(chunkMd).toCanonical();
        if (toCanonical.isIdentity()) {
            original.call(chunkMd, mapType, chunkImage);
            return;
        }

        try (ComparableNativeImage canonical = ChunkImageTurn.toCanonical(chunkImage, toCanonical)) {
            original.call(chunkMd, mapType, canonical);
        }
    }
}
