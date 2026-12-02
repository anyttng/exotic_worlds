package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.tirovolley.TiroVolley;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TiroVolley.class, remap = false)
public abstract class TiroVolleyMixin {
    @ModifyExpressionValue(method = "findRandomForwardTarget",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.RAYCAST_TOOLS_GET_ENTITY_TARGET_POSITION))
    private static Vec3 exotic_worlds$seatCandidateBesideCaster(Vec3 candidate,
            @Local(argsOnly = true) LivingEntity caster) {
        return SeamRange.toward(caster, caster.getEyePosition(), candidate);
    }
}
