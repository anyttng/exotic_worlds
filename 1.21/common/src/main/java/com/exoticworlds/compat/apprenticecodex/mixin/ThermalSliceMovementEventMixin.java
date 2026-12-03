package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.seam.SeamAim;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import jp.aquafactory.apprenticecodex.spell.thermalslice.ThermalSliceMovementEvent;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@Mixin(value = ThermalSliceMovementEvent.class, remap = false)
public abstract class ThermalSliceMovementEventMixin {
    @WrapOperation(method = "applyDashMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setDeltaMovement(DDD)V"))
    private static void exotic_worlds$dashBesidePlayer(Player player, double deltaX, double deltaY, double deltaZ,
            Operation<Void> original) {
        Vec3 folded = SeamAim.foldDelta(player, deltaX, deltaZ);
        original.call(player, folded.x, deltaY, folded.z);
    }
}
