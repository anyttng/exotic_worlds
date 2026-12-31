package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.network.packets.attachment.SteelCableBreakPacket;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SteelCableBreakPacket.class, remap = false)
public abstract class SteelCableBreakPacketMixin {
    @WrapOperation(method = "withinReach",
            at = @At(value = "INVOKE", target = InjectionTargets.VEC3_DISTANCE_TO_SQR_XYZ))
    private static double exotic_worlds$cableNearestToEye(Vec3 eye, double x, double y, double z,
            Operation<Double> original, @Local(argsOnly = true) ServerPlayer player) {
        Vec3 near = NearestCopy.toward(WorldLoopAttachments.getWrappedFoldOfReader(player.level()), eye,
                new Vec3(x, y, z));
        return original.call(eye, near.x, near.y, near.z);
    }
}
