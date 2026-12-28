package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;
import com.lycoris.loconautics.trainphysics.spawn.RerailApproach;

@Mixin(value = RerailApproach.class, remap = false)
public abstract class RerailApproachMixin {
    @ModifyReturnValue(method = "railAlongPivot", at = @At("RETURN"))
    private static @Nullable RailCarriage exotic_worlds$anchorToPivot(@Nullable RailCarriage rail,
            @Local(argsOnly = true, ordinal = 0) Vector3d pivot) {
        return RailAnchors.anchorToPoint(rail, pivot);
    }
}
