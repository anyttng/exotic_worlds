package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.apprenticecodex.FirearmAimSeat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.breachingenemy.BreachingEnemyShotgunEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = BreachingEnemyShotgunEntity.class, remap = false)
public abstract class BreachingEnemyShotgunEntityMixin {
    @ModifyExpressionValue(method = "fire",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_POSITION))
    private Vec3 exotic_worlds$seatPushedBesideShotgun(Vec3 pushed) {
        return FirearmAimSeat.besideWeapon((Entity) (Object) this, pushed);
    }
}
