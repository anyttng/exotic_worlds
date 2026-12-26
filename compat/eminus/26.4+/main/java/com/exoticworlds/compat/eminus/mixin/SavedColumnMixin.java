package com.exoticworlds.compat.eminus.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.eminus.ingest.BiomeWindow;
import com.eminus.ingest.saved.SavedChunk;
import com.eminus.ingest.saved.SavedColumn;
import com.exoticworlds.accessors.FoldHolder;
import com.exoticworlds.compat.eminus.SavedChunkOwner;
import com.exoticworlds.core.fold.WorldLoopAttachments;

@Mixin(SavedColumn.class)
public class SavedColumnMixin {
    @Shadow
    @Final
    private SavedChunk center;

    @Inject(method = "captureBiomeWindow", at = @At("HEAD"))
    private void exotic_worlds$handOverTheSavedLevelsFold(int index, CallbackInfoReturnable<BiomeWindow> cir) {
        ((FoldHolder) (Object) center.getBiomes()).exotic_worlds$setFold(
                WorldLoopAttachments.getFoldOfReader(SavedChunkOwner.getOwner(center)));
    }
}
