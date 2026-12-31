package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.railways.RailwaysInjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.railwayteam.railways.content.custom_tracks.casing.SlabUseOnCurvePacket;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerPlayer;

@Mixin(SlabUseOnCurvePacket.class)
public class SlabUseOnCurvePacketMixin {
    private static final int REACH_GATES = 2;

    @WrapOperation(method = {RailwaysInjectionTargets.HANDLE_FROM_PLAYER, "applySettings"},
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_CLOSER_THAN),
            require = REACH_GATES)
    private boolean exotic_worlds$trackReachThroughSeam(BlockPos track, Vec3i other, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) ServerPlayer player) {
        return original.call(track, SeamRange.toward(player, track, other), distanceBlocks);
    }
}
