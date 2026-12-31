package com.exoticworlds.compat.journeymap.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.exoticworlds.compat.journeymap.JourneyMapFold;

import net.minecraft.core.BlockPos;

@Mixin(targets = "journeymap.client.ui.fullscreen.layer.LayerDelegate", remap = false)
public class LayerDelegateMixin {
    @ModifyReturnValue(method = "getBlockPos", at = @At("RETURN"))
    private @Nullable BlockPos exotic_worlds$foldMouseBlock(@Nullable BlockPos original) {
        return JourneyMapFold.foldUiBlock(original);
    }
}
