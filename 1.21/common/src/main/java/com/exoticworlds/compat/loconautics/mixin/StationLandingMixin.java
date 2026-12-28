package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.station.StationLanding;

import net.minecraft.world.phys.Vec3;

@Mixin(value = StationLanding.class, remap = false)
public abstract class StationLandingMixin {
    @WrapOperation(
            method = "snapConsist(Lcom/lycoris/loconautics/trainphysics/SableTrain;"
                    + "Lcom/lycoris/loconautics/trainphysics/station/ConsistNose$Nose;DD)V",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$movedTheShortWay(Vec3 landed, Vec3 from, Operation<Vec3> original,
            @Local(argsOnly = true) SableTrain train) {
        return original.call(NearestCopy.toward(WorldLoopAttachments.getWrappedFold(train.level()), from, landed),
                from);
    }
}
