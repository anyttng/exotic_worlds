package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateSeamFold;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.state.CreateTrainShadow;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

@Mixin(value = CreateTrainShadow.class, remap = false)
public abstract class CreateTrainShadowMixin {
    @WrapOperation(method = "gap", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private static double exotic_worlds$gapToNearestCopy(Vec3 leading, Vec3 trailing, Operation<Double> original,
            @Local ResourceKey<Level> dimension) {
        return original.call(leading, CreateSeamFold.nearestCopy(dimension, leading, trailing));
    }
}
