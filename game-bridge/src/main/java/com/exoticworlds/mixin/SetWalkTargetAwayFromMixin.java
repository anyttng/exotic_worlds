package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamAim;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.Position;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.SetWalkTargetAwayFrom;
import net.minecraft.world.phys.Vec3;

@Mixin(SetWalkTargetAwayFrom.class)
public class SetWalkTargetAwayFromMixin {
    @WrapOperation(
            method = InjectionTargets.SET_WALK_TARGET_AWAY_FROM_CREATE_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_CLOSER_THAN))
    private static boolean exotic_worlds$avoidReachThroughSeam(Vec3 bodyPosition, Position avoidPosition, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) PathfinderMob body) {
        return original.call(bodyPosition, SeamRange.toward(body, bodyPosition, avoidPosition), distanceBlocks);
    }

    @WrapOperation(
            method = InjectionTargets.SET_WALK_TARGET_AWAY_FROM_CREATE_LAMBDA,
            require = 2,
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$avoidHeadingThroughSeam(Vec3 from, Vec3 to, Operation<Vec3> original,
            @Local(argsOnly = true) PathfinderMob body) {
        return SeamAim.foldDelta(body, original.call(from, to));
    }
}
