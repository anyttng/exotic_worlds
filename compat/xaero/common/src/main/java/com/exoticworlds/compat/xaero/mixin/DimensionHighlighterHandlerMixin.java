package com.exoticworlds.compat.xaero.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.exoticworlds.compat.xaero.XaeroHighlightRefresh;
import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.world.level.ChunkPos;

import xaero.common.minimap.write.MinimapWriter;

@Mixin(targets = "xaero.common.minimap.highlight.DimensionHighlighterHandler", remap = false)
public abstract class DimensionHighlighterHandlerMixin {
    @Shadow
    @Final
    private MinimapWriter writer;

    @WrapMethod(method = "requestRefresh(II)V")
    private void exotic_worlds$refreshShownCopy(int regionX, int regionZ, Operation<Void> original) {
        ChunkPos region = XaeroHighlightRefresh.regionOnCanvas(regionX, regionZ, this.writer.getLoadingMapChunkX(),
                this.writer.getLoadingMapChunkZ(), this.writer.getLoadingSideInChunks());
        original.call(ChunkPositions.getX(region), ChunkPositions.getZ(region));
    }
}
