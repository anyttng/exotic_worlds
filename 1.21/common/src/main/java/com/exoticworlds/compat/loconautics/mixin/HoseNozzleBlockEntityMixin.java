package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.content.hose.nozzle.HoseNozzleBlockEntity;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(value = HoseNozzleBlockEntity.class, remap = false)
public abstract class HoseNozzleBlockEntityMixin {
    @WrapOperation(method = "captureDockPose", at = @At(value = "INVOKE", target = InjectionTargets.VECTOR3D_SUB_INTO))
    private Vector3d exotic_worlds$nozzleNearestToHatch(Vector3d hatch, Vector3dc nozzle, Vector3d offset,
            Operation<Vector3d> original, @Local(argsOnly = true) ServerSubLevel nozzleBody) {
        return original.call(hatch, RailAnchors.nearestCopy(nozzleBody.getLevel(), hatch, nozzle), offset);
    }
}
