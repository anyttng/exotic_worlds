package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.network.PacketTargets;

import net.minecraft.core.Position;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(value = PacketTargets.class, remap = false)
public abstract class PacketTargetsMixin {
    @WrapOperation(
            method = {
                "withinReach(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;)Z",
                "canEditStation",
                "withinBlockReach"
            },
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_CLOSER_THAN))
    private static boolean exotic_worlds$targetNearestToPlayer(Vec3 from, Position target, double reach,
            Operation<Boolean> original, @Local(argsOnly = true) ServerPlayer player) {
        return original.call(from,
                NearestCopy.toward(WorldLoopAttachments.getWrappedFoldOfReader(player.level()), from, target), reach);
    }
}
