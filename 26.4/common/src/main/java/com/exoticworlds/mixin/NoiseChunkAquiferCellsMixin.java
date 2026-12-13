package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.accessors.AquiferCellsHolder;
import com.exoticworlds.accessors.FoldedRandomState;
import com.exoticworlds.engine.noise.AquiferCells;
import com.exoticworlds.engine.noise.FoldedCompileContext;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.RandomState;

@Mixin(NoiseChunk.class)
public class NoiseChunkAquiferCellsMixin {
    @ModifyExpressionValue(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/Aquifer$Config;create("
                            + "Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;"
                            + "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;"
                            + "Lnet/minecraft/world/level/levelgen/densityfunction/DensityVolume;"
                            + "Lnet/minecraft/world/level/levelgen/Aquifer$FluidPicker;)"
                            + "Lnet/minecraft/world/level/levelgen/Aquifer;"))
    private Aquifer exotic_worlds$aquiferCellsOnTheTilingGrid(Aquifer aquifer,
            @Local(argsOnly = true) RandomState randomState, @Local(argsOnly = true) Aquifer.Config aquiferConfig) {
        FoldedRandomState state = (FoldedRandomState) (Object) randomState;
        FoldedCompileContext context = state.exotic_worlds$getCompileContext();
        if (context == null || !(aquifer instanceof AquiferCellsHolder holder)) {
            return aquifer;
        }

        AquiferCells cells = state.exotic_worlds$getAquiferCells();
        if (cells == null) {
            cells = AquiferCells.compile(context, aquiferConfig);
            state.exotic_worlds$setAquiferCells(cells);
        }

        holder.exotic_worlds$setAquiferCells(cells);
        return aquifer;
    }
}
