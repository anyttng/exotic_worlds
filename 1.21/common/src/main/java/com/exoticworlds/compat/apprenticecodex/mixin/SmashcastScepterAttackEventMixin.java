package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.item.smashcastscepter.SmashcastScepterAttackEvent;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SmashcastScepterAttackEvent.class, remap = false)
public abstract class SmashcastScepterAttackEventMixin {
    @ModifyExpressionValue(method = "applyAreaKnockback",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_POSITION, ordinal = 1))
    private static Vec3 exotic_worlds$targetBesideImpact(Vec3 target,
            @Local(argsOnly = true) LivingEntity impactTarget) {
        return SeamRange.toward(impactTarget, impactTarget.position(), target);
    }
}
