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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.GoToTargetLocation;

@Mixin(GoToTargetLocation.class)
public class GoToTargetLocationMixin {
    @WrapOperation(
            method = InjectionTargets.GO_TO_TARGET_LOCATION_CREATE_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_CLOSER_THAN))
    private static boolean exotic_worlds$arrivalThroughSeam(BlockPos location, Vec3i bodyPos, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) Mob body) {
        return original.call(location, SeamRange.toward(body, location, bodyPos), distanceBlocks);
    }
}
