package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.entity.spellthrowablecard.SpellAutonomyCardEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SpellAutonomyCardEntity.class, remap = false)
public abstract class SpellAutonomyCardEntityMixin {
    @ModifyExpressionValue(method = "resolveAutonomyCastForward",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.TARGET_RESULT_HIT_POSITION))
    private Vec3 exotic_worlds$seatHitBesideCard(Vec3 hit) {
        Entity card = (Entity) (Object) this;
        return SeamRange.toward(card, card.position(), hit);
    }
}
