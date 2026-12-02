package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.catchflame.CatchFlame;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

@Mixin(value = CatchFlame.class, remap = false)
public abstract class CatchFlameMixin {
    @WrapOperation(method = "affectEntities",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideImpact(Entity target, Operation<AABB> original,
            @Local(name = "effectBounds") AABB effectBounds) {
        return FoldedBoxQuery.toward(target, effectBounds.getCenter(), original.call(target));
    }
}
