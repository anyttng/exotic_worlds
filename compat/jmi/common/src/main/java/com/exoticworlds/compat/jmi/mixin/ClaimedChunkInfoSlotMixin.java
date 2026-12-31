package com.exoticworlds.compat.jmi.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.exoticworlds.compat.ftbchunks.FtbChunksInjectionTargets;
import com.exoticworlds.compat.jmi.JmiFold;

import net.minecraft.world.level.ChunkPos;

@Mixin(targets = "me.frankv.jmi.compat.ftbchunks.infoslot.ClaimedChunkInfoSlot", remap = false)
public abstract class ClaimedChunkInfoSlotMixin {
    @ModifyExpressionValue(method = "getPolygonTitleByPlayerPos",
            at = @At(value = "INVOKE", target = FtbChunksInjectionTargets.LOCAL_PLAYER_CHUNK_POSITION),
            require = 2)
    private ChunkPos exotic_worlds$foldPlayerChunk(ChunkPos player) {
        return JmiFold.foldChunk(player);
    }
}
