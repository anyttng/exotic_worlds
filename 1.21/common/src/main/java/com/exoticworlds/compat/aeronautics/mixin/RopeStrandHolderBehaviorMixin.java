package com.exoticworlds.compat.aeronautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.exoticworlds.compat.aeronautics.RopeSeamFrame;
import com.exoticworlds.compat.sable.SableInjectionTargets;

import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;

import net.minecraft.world.phys.Vec3;

@Mixin(value = RopeStrandHolderBehavior.class, remap = false)
public class RopeStrandHolderBehaviorMixin {
    @ModifyExpressionValue(
            method = "createRope",
            at = @At(value = "INVOKE", ordinal = 0, target = SableInjectionTargets.PROJECT_OUT_OF_SUB_LEVEL))
    private Vec3 exotic_worlds$seatRopeStart(Vec3 start, @Local(argsOnly = true) RopeStrandHolderBehavior target) {
        return RopeSeamFrame.seat((RopeStrandHolderBehavior) (Object) this, target, start);
    }

    @ModifyExpressionValue(
            method = "createRope",
            at = @At(value = "INVOKE", ordinal = 1, target = SableInjectionTargets.PROJECT_OUT_OF_SUB_LEVEL))
    private Vec3 exotic_worlds$seatRopeTarget(Vec3 point, @Local(argsOnly = true) RopeStrandHolderBehavior target) {
        return RopeSeamFrame.seat((RopeStrandHolderBehavior) (Object) this, target, point);
    }
}
