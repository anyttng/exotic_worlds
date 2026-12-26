package com.exoticworlds.compat.journeymap.mixin;

import java.io.File;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.journeymap.JourneyMapFold;
import com.exoticworlds.compat.journeymap.JourneyMapInjectionTargets;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.level.ChunkPos;

import journeymap.client.model.chunk.ChunkMD;
import journeymap.client.model.map.MapType;
import journeymap.client.model.region.RegionCoord;

@Mixin(targets = "journeymap.client.model.region.RegionImageCache", remap = false)
public abstract class RegionImageCacheMixin {
    @WrapOperation(method = "getRegionImageSet(Ljourneymap/client/model/chunk/ChunkMD;"
            + "Ljourneymap/client/model/map/MapType;)Ljourneymap/client/model/region/RegionImageSet;",
            at = @At(value = "INVOKE", target = JourneyMapInjectionTargets.REGION_COORD_FROM_CHUNK_POS))
    private RegionCoord exotic_worlds$regionOfTheHeldChunk(File worldDir, MapType mapType, int chunkX, int chunkZ,
            Operation<RegionCoord> original, @Local(argsOnly = true) ChunkMD chunkMd) {
        ChunkPos canonical = JourneyMapFold.chunkSeat(chunkMd).canonical();
        return original.call(worldDir, mapType, canonical.x(), canonical.z());
    }
}
