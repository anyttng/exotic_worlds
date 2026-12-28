package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lycoris.loconautics.content.knuckle.KnuckleRailCoupler;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(value = KnuckleRailCoupler.class, remap = false)
public abstract class KnuckleRailCouplerMixin {
    @Unique
    private static final String BODY = "body";

    @Inject(method = "contactAxis", at = @At("HEAD"))
    private static void exotic_worlds$rememberBody(Vector3dc hitAxis, @Coerce Object a, @Coerce Object b,
            CallbackInfoReturnable<Vector3d> cir, @Share(BODY) LocalRef<ServerSubLevel> body) {
        body.set(((KnuckleRailBodyAccessor) a).exotic_worlds$getBody());
    }

    @WrapOperation(method = "contactAxis",
            at = @At(value = "INVOKE", target = InjectionTargets.VECTOR3D_SUB_INTO))
    private static Vector3d exotic_worlds$anchorNearOtherAnchor(Vector3d anchorB, Vector3dc anchorA, Vector3d into,
            Operation<Vector3d> original, @Share(BODY) LocalRef<ServerSubLevel> body) {
        return original.call(anchorB, RailAnchors.nearestCopy(body.get().getLevel(), anchorB, anchorA), into);
    }
}
