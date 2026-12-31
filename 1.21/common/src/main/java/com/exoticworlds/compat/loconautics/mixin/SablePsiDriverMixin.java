package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.loconautics.LoconauticsInjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.compat.create.psi.SablePsiDriver;

import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SablePsiDriver.class, remap = false)
public abstract class SablePsiDriverMixin {
    @WrapOperation(method = "connect",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.POSE_TRANSFORM_POSITION_INVERSE_INTO))
    private static Vector3d exotic_worlds$reachedPointNearBody(Pose3d pose, Vector3dc point, Vector3d into,
            Operation<Vector3d> original, @Local(argsOnly = true) ServerLevel level) {
        return original.call(pose, RailAnchors.nearestCopy(level, pose.position(), point), into);
    }

    @WrapOperation(method = "gapVector", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$ownNearFar(Vec3 farPoint, Vec3 ownPoint, Operation<Vec3> original,
            @Local(argsOnly = true, ordinal = 0) @Nullable ServerSubLevel own,
            @Local(argsOnly = true, ordinal = 1) @Nullable ServerSubLevel far) {
        ServerSubLevel body = own == null ? far : own;
        return original.call(farPoint, body == null ? ownPoint
                : NearestCopy.toward(WorldLoopAttachments.getWrappedFold(body.getLevel()), farPoint, ownPoint));
    }
}
