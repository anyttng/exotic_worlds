package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.loconautics.LoconauticsInjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.drive.TrainRunOver;

import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;

import net.minecraft.world.phys.AABB;

@Mixin(value = TrainRunOver.class, remap = false)
public abstract class TrainRunOverMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = InjectionTargets.AABB_INTERSECTS))
    private static boolean exotic_worlds$victimNearBody(AABB body, AABB victim, Operation<Boolean> original,
            @Local(argsOnly = true) SableTrain train) {
        return original.call(body, FoldedBoxQuery.toward(WorldLoopAttachments.getWrappedFold(train.level()),
                body.getCenter(), victim));
    }

    @WrapOperation(method = "touchesBody",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.POSE_TRANSFORM_POSITION_INVERSE_INTO))
    private static Vector3d exotic_worlds$cornerNearBody(Pose3d pose, Vector3dc corner, Vector3d into,
            Operation<Vector3d> original, @Local(argsOnly = true) ServerSubLevel body) {
        return original.call(pose, RailAnchors.nearestCopy(body.getLevel(), pose.position(), corner), into);
    }
}
