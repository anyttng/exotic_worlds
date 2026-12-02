package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.particle.TransferParticleEffect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TransferParticleEffect.class, remap = false)
public abstract class TransferParticleEffectMixin {
    @WrapOperation(method = "spawn", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$endBesideStart(Vec3 end, Vec3 start, Operation<Vec3> original,
            @Local(argsOnly = true) ServerLevel level) {
        return original.call(SeamRange.toward(level, start, end), start);
    }
}
