package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.LoconauticsInjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.lycoris.loconautics.trainphysics.spawn.SableTrainSpawner;

import dev.ryanhcode.sable.companion.math.Pose3d;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SableTrainSpawner.class, remap = false)
public abstract class SableTrainSpawnerMixin {
    @WrapOperation(method = "seatCar",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.POSE_TRANSFORM_POSITION_INVERSE))
    private static Vec3 exotic_worlds$railPointNearBody(Pose3d pose, Vec3 point, Operation<Vec3> original,
            @Local(argsOnly = true) ServerLevel level) {
        return original.call(pose, RailAnchors.nearestCopy(level, pose.position(), point));
    }

    @ModifyExpressionValue(method = "seatFollowerUnder",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.RAIL_CARRIAGE_AT))
    private static @Nullable RailCarriage exotic_worlds$anchorToBogey(@Nullable RailCarriage rail,
            @Local(argsOnly = true) Vector3d bogey) {
        return RailAnchors.anchorToPoint(rail, bogey);
    }

    @ModifyExpressionValue(method = "reseatOnRail",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.RAIL_CARRIAGE_AT))
    private static @Nullable RailCarriage exotic_worlds$anchorToCar(@Nullable RailCarriage rail,
            @Local(ordinal = 0) Vector3dc car) {
        return RailAnchors.anchorToPoint(rail, car);
    }
}
