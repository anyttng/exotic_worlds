package com.exoticworlds.compat.loconautics.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.rail.RailSeams;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;

import net.minecraft.world.phys.Vec3;

@Mixin(value = RailSeams.class, remap = false)
public abstract class RailSeamsMixin {
    @ModifyExpressionValue(method = {"aligned", "weld"},
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/rail/RailSeams;worldPosOf"
                            + "(Lcom/simibubi/create/content/trains/graph/TrackNodeLocation;)"
                            + "Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 1))
    private static @Nullable Vec3 exotic_worlds$secondHeadNearFirst(@Nullable Vec3 second,
            @Local(ordinal = 0) TrackNodeLocation firstHead, @Local(ordinal = 0) @Nullable Vec3 first) {
        return first == null || second == null
                ? second
                : CreateSeamFold.nearestCopy(firstHead.getDimension(), first, second);
    }

    @ModifyExpressionValue(method = {"seamLength", "seamPoint"},
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/rail/RailSeams;worldPosIn"
                            + "(Ldev/ryanhcode/sable/companion/math/Pose3dc;"
                            + "Lcom/simibubi/create/content/trains/graph/TrackNodeLocation;)"
                            + "Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 1))
    private static Vec3 exotic_worlds$jointEndNearStart(Vec3 end,
            @Local(argsOnly = true, ordinal = 0) TrackNodeLocation startHead, @Local(ordinal = 0) Vec3 start) {
        return CreateSeamFold.nearestCopy(startHead.getDimension(), start, end);
    }

    @WrapOperation(method = "weldOneSeam",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private static double exotic_worlds$distanceToNearestHead(Vec3 plotted, Vec3 candidate,
            Operation<Double> original, @Local(ordinal = 0) RailSeams.Railhead head) {
        return original.call(plotted,
                CreateSeamFold.nearestCopy(head.node().getLocation().getDimension(), plotted, candidate));
    }

    @WrapOperation(method = "nearAny", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private static double exotic_worlds$distanceToNearestNode(Vec3 head, Vec3 node, Operation<Double> original,
            @Local(argsOnly = true) TrackNodeLocation location) {
        return original.call(head, CreateSeamFold.nearestCopy(location.getDimension(), head, node));
    }
}
