package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.sacredarrow.SacredArrow;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SacredArrow.class, remap = false)
public abstract class SacredArrowMixin {
    @WrapOperation(method = "lambda$selectTarget$0",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$candidateBoxBesideEye(LivingEntity candidate, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) LivingEntity caster, @Local(argsOnly = true, ordinal = 1) Vec3 eye) {
        return FoldedBoxQuery.toward(caster, eye, original.call(candidate));
    }
}
