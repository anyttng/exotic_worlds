package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.client.gui.components.debug.DebugEntryChunkGeneration;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(DebugEntryChunkGeneration.class)
public class DebugEntryChunkGenerationMixin {
    @WrapMethod(method = "display")
    private void exotic_worlds$sampleThisWorldsField(DebugScreenDisplayer displayer, @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk, @Nullable LevelChunk serverChunk, Operation<Void> original) {
        if (!(serverOrClientLevel instanceof ServerLevel serverLevel)) {
            original.call(displayer, serverOrClientLevel, clientChunk, serverChunk);
            return;
        }

        WorldFold fold = WorldLoopAttachments.getFold(serverLevel);
        try (GenerationFoldContext.Context.FoldScope _ = GenerationFoldContext.getContext().withFold(fold)) {
            original.call(displayer, serverOrClientLevel, clientChunk, serverChunk);
        }
    }
}
