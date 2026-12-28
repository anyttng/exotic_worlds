package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.common.sable.SubLevelPassengers;

import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(value = SubLevelPassengers.class, remap = false)
public abstract class SubLevelPassengersMixin {
    @WrapOperation(method = {"passengerOf", "lambda$watch$1"},
            at = @At(value = "INVOKE",
                    target = "Ldev/ryanhcode/sable/companion/math/Pose3dc;transformPositionInverse"
                            + "(Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;"))
    private static Vector3d exotic_worlds$passengerNearBody(Pose3dc pose, Vector3dc passenger, Vector3d into,
            Operation<Vector3d> original, @Local(argsOnly = true) ServerSubLevel body) {
        return original.call(pose, RailAnchors.nearestCopy(body.getLevel(), pose.position(), passenger), into);
    }
}
