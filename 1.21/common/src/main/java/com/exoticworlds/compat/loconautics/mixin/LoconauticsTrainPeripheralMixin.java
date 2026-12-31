package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateInjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;

import net.createmod.catnip.data.Couple;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "com.lycoris.loconautics.compat.computercraft.LoconauticsTrainPeripheral", remap = false)
public abstract class LoconauticsTrainPeripheralMixin {
    @WrapOperation(method = "nearestEdgeTarget",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/compat/computercraft/LoconauticsTrainPeripheral;"
                            + "nearestOnStraight(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;D"
                            + "Lnet/minecraft/world/phys/Vec3;)[D"))
    private double[] exotic_worlds$straightNearestToItsStart(Vec3 start, Vec3 end, double length, Vec3 target,
            Operation<double[]> original, @Local TrackNodeLocation location) {
        ResourceKey<Level> dimension = location.getDimension();
        return original.call(start, CreateSeamFold.nearestCopy(dimension, start, end), length,
                CreateSeamFold.nearestCopy(dimension, start, target));
    }

    @WrapOperation(method = "nearestOnCurve",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO))
    private static double exotic_worlds$targetNearestToCurve(Vec3 point, Vec3 target, Operation<Double> original,
            @Local(argsOnly = true) TrackEdge edge) {
        return original.call(point,
                CreateSeamFold.nearestCopy(edge.node1.getLocation().getDimension(), point, target));
    }

    @ModifyExpressionValue(method = "hopDir",
            at = @At(value = "INVOKE", target = CreateInjectionTargets.TRACK_NODE_LOCATION_GET_LOCATION,
                    ordinal = 1))
    private Vec3 exotic_worlds$hopToNearestNode(Vec3 to, @Local(ordinal = 0) Vec3 from,
            @Local(argsOnly = true) Couple<TrackNode> hop) {
        return CreateSeamFold.nearestCopy(hop.getSecond().getLocation().getDimension(), from, to);
    }
}
