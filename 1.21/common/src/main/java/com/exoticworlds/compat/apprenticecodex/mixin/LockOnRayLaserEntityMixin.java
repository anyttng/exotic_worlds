package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.lockonray.LockOnRayLaserEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = LockOnRayLaserEntity.class, remap = false)
public abstract class LockOnRayLaserEntityMixin {
    @WrapOperation(method = "launch", at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideOrigin(Entity target, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 origin) {
        return FoldedBoxQuery.toward(target, origin, original.call(target));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$targetBoxBesideStep(Entity target, Operation<AABB> original,
            @Local(name = "start") Vec3 start) {
        return FoldedBoxQuery.toward(target, start, original.call(target));
    }

    @WrapOperation(method = "moveAlongCurve",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$candidateBoxBesideSample(Entity candidate, Operation<AABB> original,
            @Local(name = "from") Vec3 from) {
        return FoldedBoxQuery.toward(candidate, from, original.call(candidate));
    }
}
