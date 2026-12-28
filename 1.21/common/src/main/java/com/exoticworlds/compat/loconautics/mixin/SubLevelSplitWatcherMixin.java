package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.exoticworlds.compat.loconautics.LoconauticsInjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.lycoris.loconautics.trainphysics.spawn.SubLevelSplitWatcher;

import dev.ryanhcode.sable.companion.math.Pose3d;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SubLevelSplitWatcher.class, remap = false)
public abstract class SubLevelSplitWatcherMixin {
    @WrapOperation(method = "scanCar",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.POSE_TRANSFORM_POSITION_INVERSE))
    private static Vec3 exotic_worlds$railPointNearBody(Pose3d pose, Vec3 point, Operation<Vec3> original,
            @Local(argsOnly = true) ServerLevel level) {
        return original.call(pose, RailAnchors.nearestCopy(level, pose.position(), point));
    }

    @Inject(method = "alignToBogey", at = @At("HEAD"))
    private static void exotic_worlds$anchorToBogey(RailCarriage rail, Vector3d bogey,
            CallbackInfoReturnable<Double> cir) {
        RailAnchors.anchorToPoint(rail, bogey);
    }

    @ModifyExpressionValue(method = "idleBogeysOnRail",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.RAIL_CARRIAGE_AT))
    private static @Nullable RailCarriage exotic_worlds$anchorToIdleBogey(@Nullable RailCarriage rail,
            @Local(ordinal = 0) Vector3d bogey) {
        return RailAnchors.anchorToPoint(rail, bogey);
    }
}
