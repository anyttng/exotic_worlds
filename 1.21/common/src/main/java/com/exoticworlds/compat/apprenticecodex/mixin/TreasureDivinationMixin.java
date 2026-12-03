package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.treasuredivination.TreasureDivination;

import net.minecraft.world.level.ChunkPos;

@Mixin(value = TreasureDivination.class, remap = false)
public abstract class TreasureDivinationMixin {
    @ModifyExpressionValue(method = "scanNearestTreasure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/LevelChunk;getPos()Lnet/minecraft/world/level/ChunkPos;"))
    private ChunkPos exotic_worlds$requestedChunk(ChunkPos folded, @Local(name = "chunkX") int chunkX,
            @Local(name = "chunkZ") int chunkZ) {
        return new ChunkPos(chunkX, chunkZ);
    }
}
