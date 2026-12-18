package com.exoticworlds.compat.spiders.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.engine.seam.SeamSteering;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import tcb.spiderstpo.common.entity.goal.BetterLeapAtTargetGoal;

@Mixin(BetterLeapAtTargetGoal.class)
public class BetterLeapAtTargetGoalMixin {
    @Shadow
    @Final
    private Mob leaper;

    @ModifyVariable(method = "getProjectedVector", at = @At("HEAD"), argsOnly = true)
    private Vec3 exotic_worlds$seatTargetNearLeaper(Vec3 target) {
        return SeamSteering.nearestCopy(this.leaper, target);
    }
}
