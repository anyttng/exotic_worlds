package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.shape.cuboid.stretch.client.CuboidStretch;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;

@Mixin(Camera.class)
public class CameraMixin {
    @Shadow
    private @Nullable Entity entity;

    @Inject(method = "alignWithEntity", at = @At("HEAD"))
    private void exotic_worlds$keepHeadingInPicture(float partialTicks, CallbackInfo callback) {
        if (this.entity != null) {
            CuboidStretch.beginCamera(this.entity, partialTicks);
        }
    }

    @ModifyExpressionValue(
            method = "alignWithEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float exotic_worlds$lookAlongPicture(float yaw) {
        return CuboidStretch.shownYaw(yaw);
    }
}
