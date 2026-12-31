package com.exoticworlds.compat.loconautics.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.exoticworlds.compat.loconautics.Footprints;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.spacing.Footprint;
import com.lycoris.loconautics.trainphysics.spacing.TrainSpacing;

@Mixin(value = TrainSpacing.class, remap = false)
public abstract class TrainSpacingMixin {
    @ModifyArg(method = "scanBudget",
            at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private static Object exotic_worlds$obstacleNearTrain(Object obstacle,
            @Local(argsOnly = true) Footprint own) {
        return Footprints.nearestCopy(own, (Footprint) obstacle);
    }

    @ModifyReturnValue(method = "firstOverlap", at = @At("RETURN"))
    private static @Nullable Footprint exotic_worlds$overlapNearTrain(@Nullable Footprint overlap,
            @Local(argsOnly = true) Footprint own) {
        return overlap == null ? null : Footprints.nearestCopy(own, overlap);
    }
}
