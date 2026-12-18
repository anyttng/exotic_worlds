package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;

@Mixin(ServerLevel.class)
public class ServerLevelUncachedBiomeMixin {
    @WrapMethod(method = InjectionTargets.SERVER_LEVEL_UNCACHED_BIOME)
    private Holder<Biome> exotic_worlds$sampleThisWorldsBiomeField(int x, int y, int z,
            Operation<Holder<Biome>> original) {
        WorldFold fold = WorldLoopAttachments.getFold((ServerLevel) (Object) this);
        try (GenerationFoldContext.Context.FoldScope scope = GenerationFoldContext.getContext().withFold(fold)) {
            return original.call(x, y, z);
        }
    }
}
