package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.EntityDrawing;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.renderer.entity.DisplayRenderer;

@Mixin(DisplayRenderer.class)
public class DisplayRendererMixin {
    @ModifyReturnValue(method = "cameraYrot", at = @At("RETURN"))
    private static float exotic_worlds$faceCamera(float yaw) {
        return EntityDrawing.cameraYaw(yaw);
    }
}
