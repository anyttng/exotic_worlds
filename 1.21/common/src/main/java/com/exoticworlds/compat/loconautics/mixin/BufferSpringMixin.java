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

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(targets = "com.lycoris.loconautics.content.buffer.BufferSpring", remap = false)
public abstract class BufferSpringMixin {
    @WrapOperation(method = "pressPair", at = @At(value = "INVOKE", target = InjectionTargets.VECTOR3D_SUB_INTO))
    private static Vector3d exotic_worlds$tipNearOtherTip(Vector3d tipB, Vector3dc tipA, Vector3d into,
            Operation<Vector3d> original, @Local(argsOnly = true, ordinal = 0) ServerSubLevel body) {
        return original.call(tipB, RailAnchors.nearestCopy(body.getLevel(), tipB, tipA), into);
    }
}
