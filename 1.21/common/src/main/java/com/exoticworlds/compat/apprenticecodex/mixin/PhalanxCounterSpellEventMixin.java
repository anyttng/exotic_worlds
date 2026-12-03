package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.phalanxcharge.PhalanxCounterSpellEvent;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

@Mixin(value = PhalanxCounterSpellEvent.class, remap = false)
public abstract class PhalanxCounterSpellEventMixin {
    @ModifyExpressionValue(method = "isFromFront",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$casterBoxBesideTarget(AABB caster,
            @Local(argsOnly = true) ServerPlayer target) {
        return FoldedBoxQuery.toward(target, target.getBoundingBox().getCenter(), caster);
    }
}
