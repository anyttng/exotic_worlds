package com.exoticworlds.compat.loconautics.mixin;

import java.util.List;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.compat.loconautics.LoconauticsInjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.lycoris.loconautics.trainphysics.spawn.SableTrainSpawner;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackGraphLocation;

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

    @ModifyExpressionValue(method = "seatBogeysAlongRail",
            at = @At(value = "INVOKE", target = LoconauticsInjectionTargets.RAIL_CARRIAGE_AT))
    private static @Nullable RailCarriage exotic_worlds$anchorToFirstBogey(@Nullable RailCarriage rail,
            @Local(ordinal = 1) List<SableTrain.Bogey> seated) {
        Vector3d first = seated.isEmpty() ? null : seated.getFirst().rail().center();
        return first == null ? rail : RailAnchors.anchorToPoint(rail, first);
    }

    @ModifyExpressionValue(method = "pickLookedAtTrain",
            at = @At(value = "NEW", target = InjectionTargets.VEC3_NEW))
    private static Vec3 exotic_worlds$trainNearEye(Vec3 center, @Local ServerLevel level,
            @Local(ordinal = 0) Vec3 eye) {
        return CreateSeamFold.nearestCopy(level, eye, center);
    }

    @WrapOperation(method = "planChain", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO))
    private static double exotic_worlds$gapAcrossSeam(Vec3 at, Vec3 previous, Operation<Double> original,
            @Local(argsOnly = true) TrackGraphLocation front) {
        return original.call(at, CreateSeamFold.nearestCopy(front.edge.getFirst().getDimension(), at, previous));
    }

    @ModifyExpressionValue(method = "headingAt",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/spawn/SableTrainSpawner;pointOf"
                            + "(Lcom/simibubi/create/content/trains/graph/TrackGraphLocation;)"
                            + "Lnet/minecraft/world/phys/Vec3;"))
    private static @Nullable Vec3 exotic_worlds$nearerPointBesideCar(@Nullable Vec3 nearer,
            @Local(argsOnly = true) TrackGraphLocation front, @Local(argsOnly = true, ordinal = 2) @Nullable Vec3 at) {
        return nearer == null || at == null
                ? nearer
                : CreateSeamFold.nearestCopy(front.edge.getFirst().getDimension(), at, nearer);
    }

    @WrapOperation(method = "railTangent", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$tangentAcrossSeam(Vec3 ahead, Vec3 from, Operation<Vec3> original,
            @Local(argsOnly = true) TravellingPoint point) {
        return original.call(ahead,
                CreateSeamFold.nearestCopy(point.node1.getLocation().getDimension(), ahead, from));
    }
}
