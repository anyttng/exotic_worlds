package com.exoticworlds.compat.create.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.simibubi.create.compat.trainmap.TrainMapRenderer;
import com.exoticworlds.compat.create.client.TrainMapViewFold;

import net.minecraft.core.BlockPos;

@Mixin(value = TrainMapRenderer.class, remap = false)
public abstract class TrainMapRendererMixin {
    @WrapMethod(method = "setPixel")
    private void exotic_worlds$setFoldedPixel(int pixelX, int pixelZ, int color, Operation<Void> original) {
        long pixel = TrainMapViewFold.foldPixelNode(pixelX, pixelZ);
        original.call(BlockPos.getX(pixel), BlockPos.getZ(pixel), color);
    }

    @WrapMethod(method = "getPixel")
    private int exotic_worlds$getFoldedPixel(int pixelX, int pixelZ, Operation<Integer> original) {
        long pixel = TrainMapViewFold.foldPixelNode(pixelX, pixelZ);
        return original.call(BlockPos.getX(pixel), BlockPos.getZ(pixel));
    }

    @WrapMethod(method = "blendPixel")
    private void exotic_worlds$blendFoldedPixel(int pixelX, int pixelZ, int color, int alpha, Operation<Void> original) {
        long pixel = TrainMapViewFold.foldPixelNode(pixelX, pixelZ);
        original.call(BlockPos.getX(pixel), BlockPos.getZ(pixel), color, alpha);
    }
}
