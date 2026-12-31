package com.exoticworlds.compat.railways.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.exoticworlds.compat.create.CreateTrackFold;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.railwayteam.railways.content.switches.TrackSwitch;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;

import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;

@Mixin(TrackSwitch.class)
public class TrackSwitchMixin {
    @Unique
    private static final String TRACK_NODE_LOCATION_DIST_SQR =
            "Lcom/simibubi/create/content/trains/graph/TrackNodeLocation;distSqr(Lnet/minecraft/core/Vec3i;)D";
    @Unique
    private static final String UPDATE_EDGES =
            "updateEdges(Lcom/simibubi/create/content/trains/graph/TrackGraph;Z)V";

    @Shadow
    private @Nullable TrackNodeLocation switchPoint;

    @WrapOperation(method = {"updateExits", "sortExits", "lambda$sortExits$1"},
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_VECTOR_TO))
    private Vec3 exotic_worlds$directionThroughSeam(Vec3 from, Vec3 to, Operation<Vec3> original) {
        return original.call(from, exotic_worlds$nearest(this.switchPoint, from, to));
    }

    @WrapOperation(method = "lambda$updateExits$0",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_VECTOR_TO))
    private static Vec3 exotic_worlds$exitAheadThroughSeam(Vec3 from, Vec3 to, Operation<Vec3> original,
            Vec3 forward, TrackNodeLocation switchPoint, TrackNodeLocation exit) {
        return original.call(from, exotic_worlds$nearest(switchPoint, from, to));
    }

    @WrapOperation(method = {UPDATE_EDGES, "switchForEdges"},
            at = @At(value = "INVOKE", target = TRACK_NODE_LOCATION_DIST_SQR))
    private double exotic_worlds$nodeDistanceThroughSeam(TrackNodeLocation node, Vec3i switchPoint,
            Operation<Double> original) {
        WorldFold fold = CreateSeamFold.getWrappedFold(null, node.getDimension());
        return original.call(node,
                fold == null ? switchPoint : CreateTrackFold.nearestNodeKey(fold, node, switchPoint));
    }

    @Unique
    private static Vec3 exotic_worlds$nearest(@Nullable TrackNodeLocation inDimension, Vec3 from, Vec3 to) {
        return CreateSeamFold.nearestCopy(inDimension == null ? null : inDimension.getDimension(), from, to);
    }
}
