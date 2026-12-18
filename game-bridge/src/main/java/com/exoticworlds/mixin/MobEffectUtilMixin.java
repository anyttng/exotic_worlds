package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.Position;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.phys.Vec3;

@Mixin(MobEffectUtil.class)
public class MobEffectUtilMixin {
    @WrapOperation(
            method = InjectionTargets.MOB_EFFECT_UTIL_ADD_EFFECT_TO_PLAYERS_AROUND_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE",
                    target = InjectionTargets.VEC3_CLOSER_THAN))
    private static boolean exotic_worlds$effectRadiusThroughSeam(Vec3 origin, Position playerPosition, double radiusBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) ServerPlayer player) {
        return original.call(origin, SeamRange.toward(player, origin, playerPosition), radiusBlocks);
    }
}
