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
import net.minecraft.world.entity.monster.warden.WardenSpawnTracker;
import net.minecraft.world.phys.Vec3;

@Mixin(WardenSpawnTracker.class)
public class WardenSpawnTrackerMixin {
    @WrapOperation(
            method = InjectionTargets.WARDEN_SPAWN_TRACKER_GET_NEARBY_PLAYERS_LAMBDA,
            require = 1,
            at = @At(value = "INVOKE",
                    target = InjectionTargets.VEC3_CLOSER_THAN))
    private static boolean exotic_worlds$warningRangeThroughSeam(Vec3 playerPosition, Position shriekerOrigin,
            double distanceBlocks, Operation<Boolean> original, @Local(argsOnly = true) ServerPlayer player) {
        return original.call(playerPosition, SeamRange.toward(player, playerPosition, shriekerOrigin), distanceBlocks);
    }
}
