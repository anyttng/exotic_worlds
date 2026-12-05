package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.SocializeAtBell;

@Mixin(SocializeAtBell.class)
public class SocializeAtBellMixin {
    @WrapOperation(
            method = InjectionTargets.SOCIALIZE_AT_BELL_CREATE_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE",
                    target = InjectionTargets.BLOCK_POS_CLOSER_TO_CENTER_THAN))
    private static boolean exotic_worlds$meetingPointReachThroughSeam(BlockPos meetingPos, Position bodyPosition,
            double distanceBlocks, Operation<Boolean> original, @Local(argsOnly = true) LivingEntity body) {
        return original.call(meetingPos, SeamRange.towardCenterOf(body, meetingPos, bodyPosition), distanceBlocks);
    }
}
