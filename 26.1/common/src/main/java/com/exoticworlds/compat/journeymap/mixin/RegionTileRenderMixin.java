package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.exoticworlds.compat.journeymap.JourneyMapViews;
import com.exoticworlds.compat.journeymap.RegionTileCopies;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import journeymap.api.v2.client.display.Context.UI;
import journeymap.client.model.map.MapType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

@Mixin(targets = "journeymap.client.render.map.RegionTile", remap = false)
public abstract class RegionTileRenderMixin {
    @WrapMethod(method = "render")
    private void exotic_worlds$renderWrappedCopies(GuiGraphicsExtractor graphics, @Coerce Object quads,
            Matrix3x2fStack pose, UI context, double pixelOffsetX, double pixelOffsetZ, float alpha, MapType mapType,
            int shaderIndex, Operation<Void> original) {
        original.call(graphics, quads, pose, context, pixelOffsetX, pixelOffsetZ, alpha, mapType, shaderIndex);
        double[][] offsets = ((RegionTileCopies) this).exotic_worlds$recordTileCopies(JourneyMapViews.toView(context));
        for (double[] offset : offsets) {
            original.call(graphics, quads, pose, context, pixelOffsetX + offset[0], pixelOffsetZ + offset[1], alpha,
                    mapType, shaderIndex);
        }
    }
}
