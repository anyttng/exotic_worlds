package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.entity.broom.HoverrideBroomEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = HoverrideBroomEntity.class, remap = false)
public abstract class HoverrideBroomEntityMixin {
    @WrapOperation(method = {"lambda$applyRushAttack$1", "lambda$applyRushAttack$2"},
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$targetBoxBesideBroom(Entity target, Operation<AABB> original,
            @Local(argsOnly = true) AABB broom) {
        return FoldedBoxQuery.toward(target, broom.getCenter(), original.call(target));
    }

    @WrapOperation(method = "observeRushMovement", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private Vec3 exotic_worlds$lastRushPositionBesideBroom(Vec3 current, Vec3 last, Operation<Vec3> original) {
        return original.call(current, SeamRange.toward((Entity) (Object) this, current, last));
    }
}
