package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;

@Mixin(SonicBoom.class)
public class SonicBoomAimMixin {
    @ModifyExpressionValue(
            method = InjectionTargets.SONIC_BOOM_TICK_LAMBDA,
            require = 1,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/LivingEntity;getEyePosition()Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 exotic_worlds$boomTargetThroughSeam(Vec3 eyePosition, @Local(argsOnly = true) Warden body) {
        return SeamSteering.nearestCopy(body, eyePosition);
    }
}
