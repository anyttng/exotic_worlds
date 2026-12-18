package com.exoticworlds.compat.wover.betterx.mixin;

import org.betterx.wover.generator.impl.biomesource.end.WoverEndBiomeSource;
import org.betterx.wover.generator.impl.biomesource.nether.WoverNetherBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.FoldedQuart;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.world.level.biome.NoiseBiomeResolver;

@Mixin({WoverNetherBiomeSource.class, WoverEndBiomeSource.class})
public class WoverBiomeSourceMixin {
    @ModifyReturnValue(method = "createResolver", at = @At("RETURN"))
    private NoiseBiomeResolver exotic_worlds$foldedResolver(NoiseBiomeResolver resolver) {
        return (quartX, quartY, quartZ) -> {
            WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
            if (fold == null) {
                return resolver.getNoiseBiome(quartX, quartY, quartZ);
            }

            long folded = FoldedQuart.fold(fold, quartX, quartY, quartZ);
            return resolver.getNoiseBiome(FoldedQuart.x(folded), quartY, FoldedQuart.z(folded));
        };
    }
}
