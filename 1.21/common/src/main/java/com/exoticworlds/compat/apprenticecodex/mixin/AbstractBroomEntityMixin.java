package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.entity.broom.AbstractBroomEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = AbstractBroomEntity.class, remap = false)
public abstract class AbstractBroomEntityMixin {
    @WrapOperation(method = "observeServerRidingMovement",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private Vec3 exotic_worlds$lastRidingPositionBesideBroom(Vec3 current, Vec3 last, Operation<Vec3> original) {
        return original.call(current, SeamRange.toward((Entity) (Object) this, current, last));
    }
}
