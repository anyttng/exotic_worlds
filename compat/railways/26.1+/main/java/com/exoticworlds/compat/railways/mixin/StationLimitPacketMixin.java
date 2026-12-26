package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.railways.RailwaysInjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.railwayteam.railways.util.packet.StationLimitPacket;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;

@Mixin(StationLimitPacket.class)
public class StationLimitPacketMixin {
    @WrapOperation(method = RailwaysInjectionTargets.HANDLE_FROM_PLAYER,
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_CLOSER_THAN))
    private boolean exotic_worlds$stationReachThroughSeam(BlockPos station, Vec3i other, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) ServerPlayer sender) {
        return original.call(station, SeamRange.toward(sender, station, other), distanceBlocks);
    }
}
