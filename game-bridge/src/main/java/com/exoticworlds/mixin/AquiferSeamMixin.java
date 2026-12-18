package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;

@Mixin(targets = "net.minecraft.world.level.levelgen.Aquifer$NoiseBasedAquifer")
public class AquiferSeamMixin {
    @WrapOperation(
            method = "computeSubstance",
            at = @At(
                    value = "INVOKE",
                    target = InjectionTargets.POSITIONAL_RANDOM_FACTORY_AT))
    private RandomSource exotic_worlds$seedAquiferCellFromCanonical(
            PositionalRandomFactory factory, int gridX, int gridY, int gridZ, Operation<RandomSource> original) {
        GenerationFoldContext.Context context = GenerationFoldContext.getContext();
        ChunkPos asking = context.getAskingChunk();
        long cell = ChunkPositions.pack(gridX, gridZ);
        long canonical = asking == null
                ? context.getFold().foldChunkKey(cell)
                : context.getFold().foldChunkKeyFrom(ChunkPositions.pack(asking), cell);
        return original.call(factory, ChunkPos.getX(canonical), gridY, ChunkPos.getZ(canonical));
    }
}
