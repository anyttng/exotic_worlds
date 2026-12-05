package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Entity;

@Mixin(targets = InjectionTargets.BEE)
public class BeeMixin {
    @ModifyVariable(method = "closerThan(Lnet/minecraft/core/BlockPos;I)Z", at = @At("HEAD"), argsOnly = true)
    private BlockPos exotic_worlds$rememberedPosThroughSeam(BlockPos targetPos) {
        return SeamSteering.nearestCopy((Entity) (Object) this, targetPos);
    }

    @WrapOperation(
            method = "pathfindRandomlyTowards",
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_DIST_MANHATTAN))
    private int exotic_worlds$stepDistanceThroughSeam(BlockPos beePos, Vec3i targetPos, Operation<Integer> original) {
        return original.call(beePos, SeamRange.toward((Entity) (Object) this, beePos, targetPos));
    }
}
