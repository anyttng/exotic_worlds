package com.exoticworlds.compat.embersatlas.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.EmbersAtlasLineInjectionTargets;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import dev.tysontheember.embersatlas.client.ClientPings;
import dev.tysontheember.embersatlas.map.MapWorld;

@Mixin(value = ClientPings.class, remap = false)
public abstract class ClientPingsMixin {
    @Definition(id = "blockX", local = @Local(type = int.class, ordinal = 1, argsOnly = true))
    @Expression("blockX >> 9")
    @ModifyExpressionValue(method = EmbersAtlasLineInjectionTargets.FAR_PING_SURFACE,
            at = @At("MIXINEXTRAS:EXPRESSION"))
    private static int exotic_worlds$foldRegionX(int original, @Local(argsOnly = true) MapWorld map,
            @Local(argsOnly = true, ordinal = 1) int blockX, @Local(argsOnly = true, ordinal = 2) int blockZ) {
        return EmbersAtlasFold.regionOfBlock(
                EmbersAtlasFold.foldBlock(EmbersAtlasFold.of(map), blockX, blockZ).getX());
    }

    @Definition(id = "blockZ", local = @Local(type = int.class, ordinal = 2, argsOnly = true))
    @Expression("blockZ >> 9")
    @ModifyExpressionValue(method = EmbersAtlasLineInjectionTargets.FAR_PING_SURFACE,
            at = @At("MIXINEXTRAS:EXPRESSION"))
    private static int exotic_worlds$foldRegionZ(int original, @Local(argsOnly = true) MapWorld map,
            @Local(argsOnly = true, ordinal = 1) int blockX, @Local(argsOnly = true, ordinal = 2) int blockZ) {
        return EmbersAtlasFold.regionOfBlock(
                EmbersAtlasFold.foldBlock(EmbersAtlasFold.of(map), blockX, blockZ).getZ());
    }
}
