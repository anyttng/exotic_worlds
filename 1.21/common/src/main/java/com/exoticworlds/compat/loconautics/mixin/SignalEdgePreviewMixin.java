package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.client.CreateClientFrame;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.client.SignalEdgePreview;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;

import net.minecraft.world.phys.Vec3;

@Mixin(value = SignalEdgePreview.class, remap = false)
public abstract class SignalEdgePreviewMixin {
    @Shadow
    private static Vec3 worldOf(TrackNodeLocation frame, Vec3 local) {
        throw new AssertionError();
    }

    @WrapOperation(method = "show", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO))
    private static double exotic_worlds$nodeNearCamera(Vec3 node, Vec3 camera, Operation<Double> original) {
        return original.call(CreateClientFrame.nearestCopy(camera, node), camera);
    }

    @ModifyReturnValue(method = "at", at = @At("RETURN"))
    private static Vec3 exotic_worlds$pointBesideViewer(Vec3 point, @Local(argsOnly = true) TrackEdge edge) {
        TrackNodeLocation first = edge.node1.getLocation();
        return CreateClientFrame.inFrameOf(worldOf(first, first.getLocation()), point);
    }
}
