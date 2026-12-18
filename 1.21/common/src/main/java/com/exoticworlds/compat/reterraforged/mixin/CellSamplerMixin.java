package com.exoticworlds.compat.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.reterraforged.ReTerraForgedInjectionTargets;
import com.exoticworlds.compat.worldgen.terraforged.RtfEntry;

import net.minecraft.world.level.levelgen.DensityFunction;
import raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler;

@Mixin(value = CellSampler.class,
        targets = "raccoonman.reterraforged.world.worldgen.densityfunction.CellSampler$CacheChunk")
public abstract class CellSamplerMixin {
    @WrapOperation(method = {ReTerraForgedInjectionTargets.COMPUTE, ReTerraForgedInjectionTargets.COMPUTE_INTERMEDIARY},
            at = @At(value = "INVOKE", target = InjectionTargets.FUNCTION_CONTEXT_BLOCK_X))
    private int exotic_worlds$foldX(DensityFunction.FunctionContext context, Operation<Integer> original) {
        return RtfEntry.foldX(RtfEntry.getLapFold(), original.call(context), context.blockZ());
    }

    @WrapOperation(method = {ReTerraForgedInjectionTargets.COMPUTE, ReTerraForgedInjectionTargets.COMPUTE_INTERMEDIARY},
            at = @At(value = "INVOKE", target = InjectionTargets.FUNCTION_CONTEXT_BLOCK_Z))
    private int exotic_worlds$foldZ(DensityFunction.FunctionContext context, Operation<Integer> original) {
        return RtfEntry.foldZ(RtfEntry.getLapFold(), original.call(context));
    }
}
