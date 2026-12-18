package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.AcquirePoi;

@Mixin(AcquirePoi.class)
public class AcquirePoiMixin {
    @ModifyExpressionValue(
            method = InjectionTargets.ACQUIRE_POI_CREATE_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE", target = InjectionTargets.PATH_GET_TARGET))
    private static @Nullable BlockPos exotic_worlds$wrapClaimedPoi(@Nullable BlockPos target,
            @Local(argsOnly = true) ServerLevel level) {
        if (target == null) {
            return null;
        }

        return WorldLoopAttachments.getFold(level).fold(target);
    }
}
