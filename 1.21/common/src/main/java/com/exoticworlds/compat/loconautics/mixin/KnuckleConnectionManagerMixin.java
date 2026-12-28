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
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.lycoris.loconautics.content.knuckle.KnuckleConnectionManager;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(value = KnuckleConnectionManager.class, remap = false)
public abstract class KnuckleConnectionManagerMixin {
    @Unique
    private static final String BODY = "body";

    @Inject(method = "canMate", at = @At("HEAD"))
    private static void exotic_worlds$rememberMatingBody(@Coerce Object a, @Coerce Object b, double reach,
            CallbackInfoReturnable<Boolean> cir, @Share(BODY) LocalRef<ServerSubLevel> body) {
        body.set(((KnuckleFreeAccessor) a).exotic_worlds$getBody());
    }

    @Inject(method = "canConnect", at = @At("HEAD"))
    private static void exotic_worlds$rememberConnectingBody(@Coerce Object a, @Coerce Object b,
            CallbackInfoReturnable<Boolean> cir, @Share(BODY) LocalRef<ServerSubLevel> body) {
        body.set(((KnuckleFreeAccessor) a).exotic_worlds$getBody());
    }

    @WrapOperation(method = {"canMate", "canConnect"},
            at = @At(value = "INVOKE", target = InjectionTargets.VECTOR3D_SUB_INTO))
    private static Vector3d exotic_worlds$tipNearOtherTip(Vector3d tipB, Vector3dc tipA, Vector3d into,
            Operation<Vector3d> original, @Share(BODY) LocalRef<ServerSubLevel> body) {
        return original.call(tipB, RailAnchors.nearestCopy(body.get().getLevel(), tipB, tipA), into);
    }

    @WrapOperation(method = "hingeGap",
            at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;distance(Lorg/joml/Vector3dc;)D"))
    private static double exotic_worlds$hingeNearOtherHinge(Vector3d hingeA, Vector3dc hingeB,
            Operation<Double> original, @Local(argsOnly = true, ordinal = 0) ServerSubLevel body) {
        return original.call(hingeA, RailAnchors.nearestCopy(body.getLevel(), hingeA, hingeB));
    }
}
