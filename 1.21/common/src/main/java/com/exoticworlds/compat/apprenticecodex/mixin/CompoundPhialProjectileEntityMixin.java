package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.spell.compoundphial.CompoundPhialProjectileEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

@Mixin(value = CompoundPhialProjectileEntity.class, remap = false)
public abstract class CompoundPhialProjectileEntityMixin {
    @WrapOperation(method = "onImpact", at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideSplash(Entity target, Operation<AABB> original) {
        return FoldedBoxQuery.toward(target, ((Entity) (Object) this).position(), original.call(target));
    }
}
