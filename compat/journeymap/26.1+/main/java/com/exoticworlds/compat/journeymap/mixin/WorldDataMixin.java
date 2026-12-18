package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.journeymap.NetPose;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.core.BlockPos;

@Mixin(targets = "journeymap.client.data.WorldData", remap = false)
public abstract class WorldDataMixin {
    @ModifyExpressionValue(method = "getRegion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private static BlockPos exotic_worlds$regionUnderThePlayerOnTheNet(BlockPos client) {
        return NetPose.blockPosition(client);
    }
}
