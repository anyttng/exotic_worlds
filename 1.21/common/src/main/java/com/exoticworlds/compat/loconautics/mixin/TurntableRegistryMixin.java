package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.common.turntable.TurntableRegistry;
import com.lycoris.loconautics.trainphysics.rail.RailSeams;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;

import net.minecraft.world.phys.Vec3;

@Mixin(value = TurntableRegistry.class, remap = false)
public abstract class TurntableRegistryMixin {
    @WrapOperation(method = {"alignmentError", "entries", "scan"},
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$headFromNearestAxis(Vec3 head, Vec3 axis, Operation<Vec3> original,
            @Local(ordinal = 0) TrackNodeLocation location) {
        return original.call(CreateSeamFold.nearestCopy(location.getDimension(), axis, head), axis);
    }

    @WrapOperation(method = "addExits", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$exitFromNearestAxis(Vec3 head, Vec3 axis, Operation<Vec3> original,
            @Local(argsOnly = true, ordinal = 1) TrackNodeLocation moving) {
        return original.call(CreateSeamFold.nearestCopy(moving.getDimension(), axis, head), axis);
    }

    @WrapOperation(method = "reaches",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT, ordinal = 0))
    private static Vec3 exotic_worlds$worldHeadFromNearestAxis(Vec3 head, Vec3 axis, Operation<Vec3> original,
            @Local(argsOnly = true) RailSeams.Railhead world) {
        return original.call(CreateSeamFold.nearestCopy(world.node().getLocation().getDimension(), axis, head), axis);
    }
}
