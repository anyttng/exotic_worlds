package com.exoticworlds.compat.embersatlas.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.embersatlas.EmbersAtlasFold;
import com.exoticworlds.compat.embersatlas.ShownCells;
import com.exoticworlds.core.fold.WorldFold;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import dev.tysontheember.embersatlas.map.ExportSize;
import dev.tysontheember.embersatlas.map.MapWorld;

@Mixin(targets = "dev.tysontheember.embersatlas.client.MapExport$Job", remap = false)
public abstract class MapExportJobMixin implements ShownCells.Holder {
    @Unique
    private @Nullable ShownCells exotic_worlds$shownCells;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$findShownCells(CallbackInfo ci, @Local(argsOnly = true) MapWorld world,
            @Local(argsOnly = true, ordinal = 0) int minX, @Local(argsOnly = true, ordinal = 1) int minZ,
            @Local(argsOnly = true) ExportSize size) {
        WorldFold fold = EmbersAtlasFold.of(world);
        this.exotic_worlds$shownCells = fold == null
                ? null
                : ShownCells.of(fold, minX, minZ, minX + size.width() * size.step(),
                        minZ + size.height() * size.step());
    }

    @ModifyReturnValue(method = "covers", at = @At("RETURN"))
    private boolean exotic_worlds$coverAcrossEdge(boolean original, int regionX, int regionZ) {
        ShownCells shown = this.exotic_worlds$shownCells;
        return shown == null ? original : shown.isShowingCell(regionX, regionZ, EmbersAtlasFold.REGION_BLOCKS);
    }

    @ModifyReturnValue(method = "coversTile", at = @At("RETURN"))
    private boolean exotic_worlds$coverTileAcrossEdge(boolean original, int chunkX, int chunkZ) {
        ShownCells shown = this.exotic_worlds$shownCells;
        return shown == null ? original : shown.isShowingCell(chunkX, chunkZ, EmbersAtlasFold.CHUNK_BLOCKS);
    }

    @Override
    public @Nullable ShownCells exotic_worlds$getShownCells() {
        return this.exotic_worlds$shownCells;
    }
}
