package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.compat.apprenticecodex.FirearmAimSeat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.lethalassault.LethalAssaultRifleEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = LethalAssaultRifleEntity.class, remap = false)
public abstract class LethalAssaultRifleEntityMixin {
    @ModifyExpressionValue(method = "fire",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.TARGET_RESULT_HIT_POSITION))
    private Vec3 exotic_worlds$seatShotBesideRifle(Vec3 hit) {
        return FirearmAimSeat.besideWeapon((Entity) (Object) this, hit);
    }
}
