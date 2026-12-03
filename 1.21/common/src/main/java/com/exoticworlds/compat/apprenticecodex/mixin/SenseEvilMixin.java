package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.senseevil.SenseEvil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SenseEvil.class, remap = false)
public abstract class SenseEvilMixin {
    @ModifyExpressionValue(method = "collectUndeadSpawners",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_AT_CENTER_OF))
    private static Vec3 exotic_worlds$spawnerBesideDetectionBox(Vec3 center,
            @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) AABB detectionBox) {
        return SeamRange.toward(level, detectionBox.getCenter(), center);
    }
}
