package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

@Mixin(ClientLevel.class)
public class ClientLevelPrecipitationMixin {
    @WrapMethod(method = "getPrecipitationAt")
    private Biome.Precipitation exotic_worlds$bindPrecipitationFold(
            BlockPos pos, Operation<Biome.Precipitation> original) {
        WorldFold fold = WorldLoopAttachments.getNoiseFold((Level) (Object) this);
        try (GenerationFoldContext.Context.FoldScope _ = GenerationFoldContext.getContext().withFold(fold)) {
            return original.call(pos);
        }
    }
}
