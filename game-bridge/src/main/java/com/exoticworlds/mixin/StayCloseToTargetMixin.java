package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.StayCloseToTarget;
import net.minecraft.world.phys.Vec3;

@Mixin(StayCloseToTarget.class)
public class StayCloseToTargetMixin {
    @WrapOperation(
            method = InjectionTargets.STAY_CLOSE_TO_TARGET_CREATE_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_CLOSER_THAN))
    private static boolean exotic_worlds$followReachThroughSeam(Vec3 bodyPosition, Position targetPosition, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) LivingEntity body) {
        return original.call(bodyPosition, SeamRange.toward(body, bodyPosition, targetPosition), distanceBlocks);
    }
}
