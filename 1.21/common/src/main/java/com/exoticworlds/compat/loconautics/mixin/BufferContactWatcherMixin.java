package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;

@Mixin(targets = "com.lycoris.loconautics.content.buffer.BufferContactManager$Watcher", remap = false)
public abstract class BufferContactWatcherMixin {
    @Unique
    private static final String BODY = "body";

    @ModifyExpressionValue(method = "pair",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/content/buffer/BufferContactManager$Head;sub()"
                            + "Ldev/ryanhcode/sable/sublevel/ServerSubLevel;",
                    ordinal = 0))
    private static ServerSubLevel exotic_worlds$rememberBody(ServerSubLevel other,
            @Share(BODY) LocalRef<ServerSubLevel> body) {
        body.set(other);
        return other;
    }

    @WrapOperation(method = "pair", at = @At(value = "INVOKE", target = InjectionTargets.VECTOR3D_SUB_INTO))
    private static Vector3d exotic_worlds$tipNearOtherTip(Vector3d otherTip, Vector3dc ownTip, Vector3d into,
            Operation<Vector3d> original, @Share(BODY) LocalRef<ServerSubLevel> body) {
        return original.call(otherTip, RailAnchors.nearestCopy(body.get().getLevel(), otherTip, ownTip), into);
    }
}
