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
import net.minecraft.world.level.block.entity.BellBlockEntity;

@Mixin(BellBlockEntity.class)
public class BellBlockEntityMixin {
    @WrapOperation(
            method = "*",
            require = 4,
            at = @At(value = "INVOKE",
                    target = InjectionTargets.BLOCK_POS_CLOSER_TO_CENTER_THAN))
    private static boolean exotic_worlds$bellRangeThroughSeam(BlockPos bellPos, Position bodyPosition, double distanceBlocks,
            Operation<Boolean> original, @Local LivingEntity body) {
        return original.call(bellPos, SeamRange.towardCenterOf(body, bellPos, bodyPosition), distanceBlocks);
    }
}
