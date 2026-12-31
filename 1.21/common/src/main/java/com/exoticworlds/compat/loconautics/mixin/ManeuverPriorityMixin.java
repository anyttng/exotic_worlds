package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.create.CreateInjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.graph.TrackNode;

import net.minecraft.world.phys.Vec3;

@Mixin(targets = "com.lycoris.loconautics.trainphysics.signal.ManeuverPriority", remap = false)
public abstract class ManeuverPriorityMixin {
    @ModifyExpressionValue(method = "approach",
            at = @At(value = "INVOKE", target = CreateInjectionTargets.TRACK_NODE_LOCATION_GET_LOCATION))
    private static Vec3 exotic_worlds$junctionNearestToNose(Vec3 place, @Local Vec3 nose,
            @Local(argsOnly = true) TrackNode junction) {
        return CreateSeamFold.nearestCopy(junction.getLocation().getDimension(), nose, place);
    }
}
