package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.apprenticecodex.TargetResultFold;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.spell.tinylumberjack.TinyLumberjackSawEntity;
import jp.aquafactory.apprenticecodex.utility.RaycastTools.TargetResult;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = TinyLumberjackSawEntity.class, remap = false)
public abstract class TinyLumberjackSawEntityMixin {
    @ModifyVariable(method = "updateOwnerTarget", at = @At("HEAD"), argsOnly = true)
    private TargetResult exotic_worlds$foldTargetIntoBounds(TargetResult result) {
        return TargetResultFold.intoBounds(((Entity) (Object) this).level(), result);
    }

    @ModifyExpressionValue(method = "tickOnServer", at = @At(value = "INVOKE",
            target = "Ljp/aquafactory/apprenticecodex/spell/tinylumberjack/TinyLumberjackSawEntity;getStandbyPosition()Lnet/minecraft/world/phys/Vec3;",
            ordinal = 1))
    private Vec3 exotic_worlds$seatStandbyBesideSaw(Vec3 standby) {
        Entity saw = (Entity) (Object) this;
        return SeamRange.toward(saw, saw.position(), standby);
    }

    @WrapOperation(method = "moveToTarget", at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR))
    private double exotic_worlds$compareTargetThroughSeam(Vec3 stored, Vec3 target, Operation<Double> original) {
        return original.call(stored, SeamRange.toward((Entity) (Object) this, stored, target));
    }

    @WrapOperation(method = "moveToTarget",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_SUBTRACT, ordinal = 1))
    private Vec3 exotic_worlds$stepThroughSeam(Vec3 target, Vec3 start, Operation<Vec3> original) {
        return original.call(SeamRange.toward((Entity) (Object) this, start, target), start);
    }
}
