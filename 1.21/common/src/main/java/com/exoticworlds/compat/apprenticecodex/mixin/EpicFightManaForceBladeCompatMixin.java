package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.compat.epicfight.EpicFightManaForceBladeCompat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(value = EpicFightManaForceBladeCompat.class, remap = false)
public abstract class EpicFightManaForceBladeCompatMixin {
    @WrapOperation(method = "isDamageSourceInFront", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$sourceBesideDefender(Vec3 source, Vec3 defenderPosition,
            Operation<Vec3> original, @Local ServerPlayer defender) {
        return original.call(SeamRange.toward(defender, defenderPosition, source), defenderPosition);
    }
}
