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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.RingBell;

@Mixin(RingBell.class)
public class RingBellMixin {
    @WrapOperation(
            method = InjectionTargets.RING_BELL_CREATE_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_CLOSER_THAN))
    private static boolean exotic_worlds$bellReachThroughSeam(BlockPos bellPos, Vec3i bodyPos, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) LivingEntity body) {
        return original.call(bellPos, SeamRange.toward(body, bellPos, bodyPos), distanceBlocks);
    }
}
