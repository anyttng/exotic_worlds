package com.exoticworlds.compat.journeymap.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.compat.journeymap.JourneyMapSeams;

import journeymap.client.render.JmRenderRouter;
import journeymap.client.render.draw.DrawPolygonStep;
import journeymap.client.render.map.Renderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

@Mixin(targets = "journeymap.client.render.map.PolygonGeometryDrawPass", remap = false)
public abstract class PolygonGeometryDrawPassMixin {
    @Inject(method = "draw", at = @At("HEAD"))
    private void exotic_worlds$drawSeamLines(GuiGraphicsExtractor graphics, Matrix3x2fStack pose,
            List<? extends DrawPolygonStep> polygonSteps, double xOffsetPixels, double yOffsetPixels, Renderer renderer,
            double fontScale, double rotation, CallbackInfo ci) {
        if (!(renderer instanceof JourneyMapSeams seams)) {
            return;
        }

        List<JourneyMapSeams.Rect> rects = seams.exotic_worlds$seamRects(xOffsetPixels, yOffsetPixels);
        if (rects.isEmpty()) {
            return;
        }

        Matrix3x2f poseSnapshot = new Matrix3x2f(pose);
        for (JourneyMapSeams.Rect rect : rects) {
            JmRenderRouter.addGuiElement(graphics, new ColoredRectangleRenderState(RenderPipelines.GUI,
                    TextureSetup.noTexture(), poseSnapshot, rect.minXPixels(), rect.minYPixels(), rect.maxXPixels(),
                    rect.maxYPixels(), JourneyMapSeams.SEAM_ARGB, JourneyMapSeams.SEAM_ARGB, null));
        }
    }
}
