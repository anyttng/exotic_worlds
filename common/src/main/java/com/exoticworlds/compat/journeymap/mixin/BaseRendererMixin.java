package com.exoticworlds.compat.journeymap.mixin;

import java.util.Collection;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.compat.journeymap.JourneyMapFold;
import com.exoticworlds.compat.journeymap.SlopeOffsets;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import journeymap.client.model.block.BlockCoordIntPair;
import journeymap.client.model.chunk.ChunkMD;

@Mixin(targets = "journeymap.client.cartography.render.BaseRenderer", remap = false)
public abstract class BaseRendererMixin {
    @WrapMethod(method = "calculateSlope")
    private float exotic_worlds$slopeInTheNetFrame(ChunkMD chunkMd, Collection<BlockCoordIntPair> offsets, int x, int y,
            int z, boolean isSurface, Integer vSlice, int sliceMinY, int sliceMaxY, Operation<Float> original) {
        return original.call(chunkMd, SlopeOffsets.inClientFrame(offsets, JourneyMapFold.chunkSeat(chunkMd).toCanonical()),
                x, y, z, isSurface, vSlice, sliceMinY, sliceMaxY);
    }
}
