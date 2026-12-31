package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.shape.cuboid.stretch.client.CuboidStretch;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;

@Mixin(Camera.class)
public class CameraMixin {
    @Inject(method = "setup", at = @At("HEAD"))
    private void exotic_worlds$keepHeadingInPicture(BlockGetter level, Entity entity, boolean isDetached,
            boolean isMirrored, float partialTicks, CallbackInfo callback) {
        CuboidStretch.beginCamera(entity, partialTicks);
    }

    @ModifyExpressionValue(
            method = "setup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float exotic_worlds$lookAlongPicture(float yaw) {
        return CuboidStretch.shownYaw(yaw);
    }
}
