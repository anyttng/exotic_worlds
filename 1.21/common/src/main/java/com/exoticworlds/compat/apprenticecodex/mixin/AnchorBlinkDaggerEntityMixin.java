package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.anchorblink.AnchorBlinkDaggerEntity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(value = AnchorBlinkDaggerEntity.class, remap = false)
public abstract class AnchorBlinkDaggerEntityMixin {
    @WrapOperation(method = "isBeyondMaximumRange",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private double exotic_worlds$impactBesideOwner(Vec3 ownerPosition, Vec3 impact, Operation<Double> original,
            @Local(argsOnly = true) ServerPlayer owner) {
        return original.call(ownerPosition, SeamRange.toward(owner, ownerPosition, impact));
    }
}
