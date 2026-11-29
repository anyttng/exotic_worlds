package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.journeymap.NetPose;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.phys.Vec3;

@Mixin(targets = "journeymap.client.command.CmdChatPosition", remap = false)
public abstract class CmdChatPositionMixin {
    @ModifyExpressionValue(method = "execute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;position()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 exotic_worlds$chattedPositionOnTheNet(Vec3 client) {
        return NetPose.position(client);
    }
}
