package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

@Mixin(targets = "com.lycoris.loconautics.trainphysics.spacing.RouteScout", remap = false)
public abstract class RouteScoutMixin {
    @ModifyExpressionValue(method = "scan",
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_CONTAINING))
    private static BlockPos exotic_worlds$blockInsideBounds(BlockPos block,
            @Local(argsOnly = true) ServerLevel level) {
        return CreateSeamFold.canonical(level, block);
    }
}
