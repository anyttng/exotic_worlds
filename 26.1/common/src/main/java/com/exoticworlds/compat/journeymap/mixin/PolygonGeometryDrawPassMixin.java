package com.exoticworlds.compat.journeymap.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.journeymap.JourneyMapSeams;
import com.mojang.blaze3d.vertex.VertexConsumer;

import journeymap.client.render.JMRenderTypes;
import journeymap.client.render.draw.DrawPolygonStep;
import journeymap.client.render.draw.DrawUtil;
import journeymap.client.render.map.Renderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix3x2fStack;

@Mixin(targets = "journeymap.client.render.map.PolygonGeometryDrawPass", remap = false)
public abstract class PolygonGeometryDrawPassMixin {
    @Inject(method = "draw", at = @At("HEAD"))
    private void exotic_worlds$drawSeamLines(GuiGraphicsExtractor graphics, Matrix3x2fStack pose,
            MultiBufferSource.BufferSource buffers, List<? extends DrawPolygonStep> polygonSteps, double xOffsetPixels,
            double yOffsetPixels, Renderer renderer, double fontScale, double rotation, CallbackInfo ci) {
        if (!(renderer instanceof JourneyMapSeams seams)) {
            return;
        }

        List<JourneyMapSeams.Rect> rects = seams.exotic_worlds$seamRects(xOffsetPixels, yOffsetPixels);
        if (rects.isEmpty()) {
            return;
        }

        VertexConsumer seamQuads = buffers.getBuffer(JMRenderTypes.RECTANGLE_RENDER_TYPE);
        for (JourneyMapSeams.Rect rect : rects) {
            DrawUtil.drawRectangle(pose, seamQuads, rect.minXPixels(), rect.minYPixels(),
                    rect.maxXPixels() - rect.minXPixels(), rect.maxYPixels() - rect.minYPixels(),
                    JourneyMapSeams.SEAM_ARGB & 0xFFFFFF, JourneyMapSeams.SEAM_ARGB >>> 24);
        }
    }
}
