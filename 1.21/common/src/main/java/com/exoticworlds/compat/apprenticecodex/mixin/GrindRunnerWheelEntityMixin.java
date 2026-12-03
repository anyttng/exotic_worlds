package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.grindrunner.GrindRunnerWheelEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = GrindRunnerWheelEntity.class, remap = false)
public abstract class GrindRunnerWheelEntityMixin {
    @ModifyExpressionValue(method = "updateAimByOwnerLook",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.TARGET_RESULT_HIT_POSITION))
    private Vec3 exotic_worlds$seatHitBesideWheel(Vec3 hit) {
        Entity wheel = (Entity) (Object) this;
        return SeamRange.toward(wheel, wheel.position(), hit);
    }

    @ModifyExpressionValue(method = "lambda$processNearbyItems$1",
            at = @At(value = "INVOKE", target = InjectionTargets.ITEM_ENTITY_POSITION))
    private Vec3 exotic_worlds$seatItemBesideWheel(Vec3 item) {
        Entity wheel = (Entity) (Object) this;
        return SeamRange.toward(wheel, wheel.position(), item);
    }
}
