package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.item.psychicdrivegauntlets.PsychicDriveGauntletsMining;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@Mixin(value = PsychicDriveGauntletsMining.class, remap = false)
public abstract class PsychicDriveGauntletsMiningMixin {
    @WrapOperation(method = "canMine", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private double exotic_worlds$contactBesideEye(Vec3 eye, Vec3 contact, Operation<Double> original,
            @Local(argsOnly = true) Player owner) {
        return original.call(eye, SeamRange.toward(owner, eye, contact));
    }
}
