package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.create.CreateInjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.portal.PortalFrame;
import com.lycoris.loconautics.trainphysics.portal.TrainPortalCrossing;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TrainPortalCrossing.class, remap = false)
public abstract class TrainPortalCrossingMixin {
    @ModifyExpressionValue(method = "holdFarChunks",
            at = @At(value = "INVOKE", target = CreateInjectionTargets.TRAVELLING_POINT_GET_POSITION))
    private static Vec3 exotic_worlds$noseBesidePortal(Vec3 nose, @Local(argsOnly = true) ServerLevel far,
            @Local(argsOnly = true) PortalFrame frame) {
        return CreateSeamFold.nearestCopy(far, frame.farPoint(), nose);
    }
}
