package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.ai.goal.FollowMobGoal;
import net.minecraft.world.phys.Vec3;

@Mixin(FollowMobGoal.class)
public class FollowMobGoalLookMixin {
    @Shadow
    @Final
    private Mob mob;

    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/control/LookControl;getWantedPosition()Lnet/minecraft/world/phys/Vec3;"))
    private @Nullable Vec3 exotic_worlds$wantedLookThroughSeam(LookControl lookControl, Operation<@Nullable Vec3> original) {
        Vec3 wanted = original.call(lookControl);
        if (wanted == null || ((FoldSource) this.mob).exotic_worlds$getWrappedFold() == null) {
            return wanted;
        }

        Vec3 near = SeamSteering.nearestCopy(this.mob, new Vec3(wanted.x, this.mob.getY(), wanted.z));
        return new Vec3(near.x, wanted.y, near.z);
    }
}
