package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.sacredarrow.SacredArrowEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SacredArrowEntity.class, remap = false)
public abstract class SacredArrowEntityMixin {
    @WrapOperation(method = "updateHoming",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideArrow(Entity target, Operation<AABB> original) {
        Entity arrow = (Entity) (Object) this;
        return FoldedBoxQuery.toward(target, arrow.position(), original.call(target));
    }

    @WrapOperation(method = "hitAlongPath",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$candidateBoxBesidePath(Entity candidate, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 start) {
        return FoldedBoxQuery.toward(candidate, start, original.call(candidate));
    }
}
