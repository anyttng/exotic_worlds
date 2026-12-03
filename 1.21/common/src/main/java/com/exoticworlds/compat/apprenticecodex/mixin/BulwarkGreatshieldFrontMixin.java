package com.exoticworlds.compat.apprenticecodex.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = LivingEntity.class, priority = 1100, remap = false)
public abstract class BulwarkGreatshieldFrontMixin {
    @ModifyExpressionValue(method = "apprentice_codex$isFromFront",
            at = @At(value = "INVOKE", target = InjectionTargets.DAMAGE_SOURCE_GET_SOURCE_POSITION))
    private static @Nullable Vec3 exotic_worlds$sourcePositionBesideDefender(@Nullable Vec3 origin,
            @Local(argsOnly = true) LivingEntity defender) {
        return origin == null ? null : SeamRange.toward(defender, defender.position(), origin);
    }
}
