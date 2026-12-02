package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.spell.servantgaze.ServantGazeStaffEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = ServantGazeStaffEntity.class, remap = false)
public abstract class ServantGazeStaffEntityMixin {
    @WrapOperation(method = "firePendingShot", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT))
    private Vec3 exotic_worlds$storedEyeBesideStaff(Vec3 storedEye, Vec3 start, Operation<Vec3> original) {
        return original.call(SeamRange.toward((Entity) (Object) this, start, storedEye), start);
    }

    @ModifyExpressionValue(method = "hasLineOfSight",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_EYE_POSITION))
    private Vec3 exotic_worlds$targetEyeBesideStaff(Vec3 eye) {
        Entity staff = (Entity) (Object) this;
        return SeamRange.toward(staff, staff.position(), eye);
    }
}
