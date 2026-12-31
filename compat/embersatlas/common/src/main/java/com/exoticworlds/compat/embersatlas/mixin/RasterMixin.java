package com.exoticworlds.compat.embersatlas.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

import net.minecraft.core.BlockPos;

import dev.tysontheember.embersatlas.map.MapWorld;
import dev.tysontheember.embersatlas.map.Region;

@Mixin(targets = "dev.tysontheember.embersatlas.map.Raster", remap = false)
public abstract class RasterMixin {
    private static final String EDGE_FOLD = "edgeFold";

    @Inject(method = "pixels", at = @At("HEAD"))
    private static void exotic_worlds$findEdge(CallbackInfo ci, @Local(argsOnly = true) MapWorld map,
            @Local(argsOnly = true) Region region, @Local(argsOnly = true, ordinal = 0) int tileX,
            @Local(argsOnly = true, ordinal = 1) int tileZ, @Share(EDGE_FOLD) LocalRef<@Nullable WorldFold> edgeFold) {
        WorldFold fold = EmbersAtlasFold.of(map);
        boolean isInland = EmbersAtlasFold.isTileShadedInsideWorld(fold,
                region.rx * EmbersAtlasFold.REGION_BLOCKS + tileX * EmbersAtlasFold.CHUNK_BLOCKS,
                region.rz * EmbersAtlasFold.REGION_BLOCKS + tileZ * EmbersAtlasFold.CHUNK_BLOCKS);
        edgeFold.set(isInland ? null : fold);
    }

    @Expression("? * 24 + ?")
    @ModifyExpressionValue(method = "pixels", at = @At(value = "MIXINEXTRAS:EXPRESSION", ordinal = 0))
    private static int exotic_worlds$readAcrossEdge(int original, @Local(ordinal = 10) LocalIntRef blockX,
            @Local(ordinal = 11) LocalIntRef blockZ, @Share(EDGE_FOLD) LocalRef<@Nullable WorldFold> edgeFold) {
        WorldFold fold = edgeFold.get();
        if (fold != null) {
            BlockPos stored = EmbersAtlasFold.foldBlock(fold, blockX.get(), blockZ.get());
            blockX.set(stored.getX());
            blockZ.set(stored.getZ());
        }

        return original;
    }
}
