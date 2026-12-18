package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.SetClosestHomeAsWalkTarget;

@Mixin(SetClosestHomeAsWalkTarget.class)
public class SetClosestHomeAsWalkTargetMixin {
    @WrapOperation(
            method = InjectionTargets.SET_CLOSEST_HOME_AS_WALK_TARGET_CREATE_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_DIST_SQR))
    private static double exotic_worlds$homeDistanceThroughSeam(BlockPos homePos, Vec3i bodyPos, Operation<Double> original,
            @Local(argsOnly = true) PathfinderMob body) {
        return original.call(homePos, SeamRange.toward(body, homePos, bodyPos));
    }
}
