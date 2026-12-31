package com.exoticworlds.compat.loconautics.mixin;

import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.loconautics.RailAnchors;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.content.schedule.destination.CoupleInstruction;

import net.minecraft.world.level.Level;

@Mixin(value = CoupleInstruction.class, remap = false)
public abstract class CoupleInstructionMixin {
    @WrapOperation(method = "start",
            at = @At(value = "INVOKE", target = InjectionTargets.VECTOR3D_DISTANCE))
    private double exotic_worlds$runFromNearestStart(Vector3d from, Vector3dc at, Operation<Double> original,
            @Local(argsOnly = true) Level level) {
        return original.call(from, RailAnchors.nearestCopy(level, from, at));
    }
}
