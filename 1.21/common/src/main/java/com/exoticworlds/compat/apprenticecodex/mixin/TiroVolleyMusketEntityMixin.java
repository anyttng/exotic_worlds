package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.compat.apprenticecodex.FirearmAimSeat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.tirovolley.TiroVolleyMusketEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TiroVolleyMusketEntity.class, remap = false)
public abstract class TiroVolleyMusketEntityMixin {
    @ModifyExpressionValue(method = {"setup", "tickOnServer", "tryFire", "hasClearShot"},
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.RAYCAST_TOOLS_GET_ENTITY_TARGET_POSITION))
    private Vec3 exotic_worlds$seatTargetBesideMusket(Vec3 target) {
        return FirearmAimSeat.besideWeapon((Entity) (Object) this, target);
    }
}
