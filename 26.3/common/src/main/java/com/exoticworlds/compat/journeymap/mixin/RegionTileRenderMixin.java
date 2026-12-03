package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.journeymap.JourneyMapViews;
import com.exoticworlds.compat.journeymap.RegionTileCopies;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;

import journeymap.api.v2.common.Context.UI;
import journeymap.client.model.map.MapType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

@Mixin(targets = "journeymap.client.render.map.RegionTile", remap = false)
public abstract class RegionTileRenderMixin {
    @Unique
    private static boolean exotic_worlds$isDrawingCopies;

    @Shadow(remap = false)
    public abstract void render(GuiGraphicsExtractor graphics, Matrix3x2fStack pose, UI context,
            double pixelOffsetX, double pixelOffsetZ, float alpha, MapType mapType, RenderPipeline pipeline);

    @Inject(method = "render", at = @At("TAIL"))
    private void exotic_worlds$renderWrappedCopies(GuiGraphicsExtractor graphics, Matrix3x2fStack pose, UI context,
            double pixelOffsetX, double pixelOffsetZ, float alpha, MapType mapType, RenderPipeline pipeline,
            CallbackInfo ci) {
        if (exotic_worlds$isDrawingCopies) {
            return;
        }

        double[][] offsets = ((RegionTileCopies) this).exotic_worlds$recordTileCopies(JourneyMapViews.toView(context));
        exotic_worlds$isDrawingCopies = true;
        try {
            for (double[] offset : offsets) {
                this.render(graphics, pose, context, pixelOffsetX + offset[0], pixelOffsetZ + offset[1], alpha, mapType,
                        pipeline);
            }
        } finally {
            exotic_worlds$isDrawingCopies = false;
        }
    }
}
