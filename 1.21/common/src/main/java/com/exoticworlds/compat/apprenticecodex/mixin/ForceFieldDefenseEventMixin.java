package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.forcefield.ForceFieldDefenseEvent;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = ForceFieldDefenseEvent.class, remap = false)
public abstract class ForceFieldDefenseEventMixin {
    @ModifyExpressionValue(method = {"shouldInterceptProjectile", "tryDeflectProjectile", "tryCatchProjectile"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/Projectile;position()Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 exotic_worlds$projectileBesideCaster(Vec3 projectile,
            @Local(argsOnly = true) LivingEntity caster) {
        return SeamRange.toward(caster, caster.position(), projectile);
    }

    @ModifyExpressionValue(method = {"isCloseRangeAttack", "getMeleeInterceptPosition", "getMeleeInterceptNormal",
            "getRangedInterceptPosition"},
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$attackerBoxBesideDefender(AABB attacker,
            @Local(argsOnly = true) LivingEntity defender) {
        return FoldedBoxQuery.toward(defender, defender.getBoundingBox().getCenter(), attacker);
    }

    @WrapOperation(method = "getInterceptNormal",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private static Vec3 exotic_worlds$pointBesideCasterEye(Vec3 point, Vec3 eye, Operation<Vec3> original,
            @Local(argsOnly = true) LivingEntity caster) {
        return original.call(SeamRange.toward(caster, eye, point), eye);
    }
}
