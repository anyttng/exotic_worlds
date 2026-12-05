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
import net.minecraft.world.entity.ai.behavior.LocateHidingPlace;

@Mixin(LocateHidingPlace.class)
public class LocateHidingPlaceMixin {
    @WrapOperation(
            method = {InjectionTargets.LOCATE_HIDING_PLACE_CREATE_LAMBDA,
                    InjectionTargets.LOCATE_HIDING_PLACE_CREATE_SECOND_LAMBDA},
            require = 2,
            at = @At(value = "INVOKE",
                    target = InjectionTargets.BLOCK_POS_CLOSER_TO_CENTER_THAN),
            expect = 2)
    private static boolean exotic_worlds$hidingPlaceReachThroughSeam(BlockPos hidingPos, Position bodyPosition,
            double distanceBlocks, Operation<Boolean> original, @Local(argsOnly = true) LivingEntity body) {
        return original.call(hidingPos, SeamRange.towardCenterOf(body, hidingPos, bodyPosition), distanceBlocks);
    }
}
