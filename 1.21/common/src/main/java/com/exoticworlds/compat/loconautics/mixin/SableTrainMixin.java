package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.loconautics.RailAnchors;
import com.lycoris.loconautics.trainphysics.SableTrain;

@Mixin(value = SableTrain.class, remap = false)
public abstract class SableTrainMixin {
    @Shadow
    private SableTrain.Car car;

    @Inject(method = {"<init>", "swapRails", "replaceCar", "setBogeys"}, at = @At("RETURN"))
    private void exotic_worlds$anchorRailsToBody(CallbackInfo ci) {
        RailAnchors.anchorToBody(this.car);
    }
}
