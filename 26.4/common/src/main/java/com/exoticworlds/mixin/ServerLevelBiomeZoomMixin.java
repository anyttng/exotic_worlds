package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.accessors.BiomeZoomOwner;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.BiomeManager;

@Mixin(ServerLevel.class)
public class ServerLevelBiomeZoomMixin {
    @ModifyExpressionValue(
            method = "<init>*",
            at = @At(
                    value = "NEW",
                    target = "(Lnet/minecraft/world/level/biome/NoiseBiomeResolver;J)"
                            + "Lnet/minecraft/world/level/biome/BiomeManager;"))
    private BiomeManager exotic_worlds$ownTheUncachedZoom(BiomeManager zoom) {
        ((BiomeZoomOwner) zoom).exotic_worlds$setOwner((ServerLevel) (Object) this);
        return zoom;
    }
}
