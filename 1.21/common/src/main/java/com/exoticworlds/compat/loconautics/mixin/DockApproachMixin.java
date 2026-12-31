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
import com.lycoris.loconautics.trainphysics.drive.DockApproach;

import net.minecraft.server.level.ServerLevel;

@Mixin(value = DockApproach.class, remap = false)
public abstract class DockApproachMixin {
    @WrapOperation(method = "pull", at = @At(value = "INVOKE", target = InjectionTargets.VECTOR3D_SUB))
    private static Vector3d exotic_worlds$tipNearPartnerTip(Vector3d partnerTip, Vector3dc tip,
            Operation<Vector3d> original, @Local(argsOnly = true) ServerLevel level) {
        return original.call(partnerTip, RailAnchors.nearestCopy(level, partnerTip, tip));
    }
}
