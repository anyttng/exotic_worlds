package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.flyswatter.FlySwatterProjectileEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = FlySwatterProjectileEntity.class, remap = false)
public abstract class FlySwatterProjectileEntityMixin {
    @WrapOperation(method = "launch", at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$aimBoxBesideMuzzle(Entity target, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 1) Vec3 muzzle) {
        return FoldedBoxQuery.toward(target, muzzle, original.call(target));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$aimBoxBesideStep(Entity target, Operation<AABB> original,
            @Local(name = "start") Vec3 start) {
        return FoldedBoxQuery.toward(target, start, original.call(target));
    }

    @WrapOperation(method = "findEntityHit",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private AABB exotic_worlds$candidateBoxBesideSegment(Entity candidate, Operation<AABB> original,
            @Local(argsOnly = true, ordinal = 0) Vec3 from) {
        return FoldedBoxQuery.toward(candidate, from, original.call(candidate));
    }

    @ModifyVariable(method = "isBlockedByWall", at = @At("STORE"), name = "point")
    private Vec3 exotic_worlds$wallPointBesideCenter(Vec3 point, @Local(argsOnly = true, ordinal = 0) Vec3 center) {
        return SeamRange.toward((Entity) (Object) this, center, point);
    }
}
