package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.common.dock.DockPolling;

import dev.ryanhcode.sable.sublevel.SubLevel;

import net.minecraft.world.phys.Vec3;

@Mixin(value = DockPolling.class, remap = false)
public abstract class DockPollingMixin {
    @WrapOperation(method = "poll", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private static double exotic_worlds$dockNearestToCandidate(Vec3 candidate, Vec3 dock, Operation<Double> original,
            @Local SubLevel body) {
        return original.call(candidate,
                NearestCopy.toward(WorldLoopAttachments.getWrappedFoldOfReader(body.getLevel()), candidate, dock));
    }
}
