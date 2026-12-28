package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.LoconauticsInjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.sublevel.SablePlotFrame;

import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(value = SablePlotFrame.class, remap = false)
public abstract class SablePlotFrameMixin {
    @WrapOperation(method = "toLocalPos",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.POSE_TRANSFORM_POSITION_INVERSE_INTO))
    private static Vector3d exotic_worlds$worldPointNearBody(Pose3d pose, Vector3dc point, Vector3d into,
            Operation<Vector3d> original, @Local(argsOnly = true) ServerSubLevel body) {
        return original.call(pose, RailAnchors.nearestCopy(body.getLevel(), pose.position(), point), into);
    }
}
