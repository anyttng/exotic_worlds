package com.exoticworlds.compat.ftbchunks.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.exoticworlds.compat.ftbchunks.FtbChunksFold;
import com.exoticworlds.compat.ftbchunks.FtbChunksInjectionTargets;
import com.exoticworlds.compat.ftbchunks.FtbChunksLineInjectionTargets;

import dev.ftb.mods.ftbchunks.client.map.MapChunk;
import dev.ftb.mods.ftbchunks.client.map.MapRegionData;
import dev.ftb.mods.ftblibrary.math.XZ;

@Mixin(targets = FtbChunksLineInjectionTargets.CHUNK_BUTTON, remap = false)
public abstract class ChunkButtonMixin {
    @WrapOperation(method = "<init>",
            at = @At(value = "INVOKE", target = FtbChunksInjectionTargets.XZ_REGION_FROM_CHUNK))
    private XZ exotic_worlds$foldRegionKey(int chunkX, int chunkZ, Operation<XZ> original) {
        XZ chunk = FtbChunksFold.chunkOf(chunkX, chunkZ);
        return original.call(chunk.x(), chunk.z());
    }

    @WrapOperation(method = "<init>",
            at = @At(value = "INVOKE",
                    target = "Ldev/ftb/mods/ftbchunks/client/map/MapRegionData;getChunk(Ldev/ftb/mods/ftblibrary/math/XZ;)"
                            + "Ldev/ftb/mods/ftbchunks/client/map/MapChunk;"))
    private MapChunk exotic_worlds$foldChunkKey(MapRegionData data, XZ chunk, Operation<MapChunk> original) {
        return original.call(data, FtbChunksFold.chunkOf(chunk));
    }

    @ModifyExpressionValue(method = "tick",
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
                    target = FtbChunksLineInjectionTargets.CHUNK_BUTTON_CHUNK_POS))
    private XZ exotic_worlds$foldExpiryKey(XZ original) {
        return FtbChunksFold.chunkOf(original);
    }
}
