package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.rail.RailEdgeSearch;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(value = RailEdgeSearch.class, remap = false)
public abstract class RailEdgeSearchMixin {
    @WrapOperation(method = "nearest",
            at = @At(value = "INVOKE",
                    target = "Lcom/lycoris/loconautics/trainphysics/rail/RailEdgeSearch;horizontalSqr"
                            + "(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)D"))
    private static double exotic_worlds$distanceFromNearestStart(Vec3 start, Vec3 origin, Operation<Double> original,
            @Local(argsOnly = true) ResourceKey<Level> dimension) {
        return original.call(CreateSeamFold.nearestCopy(dimension, origin, start), origin);
    }

    @ModifyExpressionValue(method = "nearestOnEdge",
            at = @At(value = "INVOKE",
                    target = "Lcom/simibubi/create/content/trains/graph/TrackEdge;getPosition"
                            + "(Lcom/simibubi/create/content/trains/graph/TrackGraph;D)"
                            + "Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 0))
    private static Vec3 exotic_worlds$samplePointNearSearch(Vec3 point,
            @Local(argsOnly = true, ordinal = 0) TrackNodeLocation first,
            @Local(argsOnly = true, ordinal = 0) Vec3 origin) {
        return CreateSeamFold.nearestCopy(first.getDimension(), origin, point);
    }
}
