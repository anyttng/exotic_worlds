package com.exoticworlds.compat.journeymap.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.journeymap.NetPose;
import com.exoticworlds.compat.journeymap.OverlayCopies;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import journeymap.api.v2.client.model.ShapeProperties;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.joml.Matrix3x2fStack;

@Mixin(targets = "journeymap.client.render.draw.DrawPolygonStep", remap = false)
public abstract class DrawPolygonStepMixin {
    @ModifyExpressionValue(method = "isTextInMinimap",
            at = @At(value = "INVOKE", target = InjectionTargets.LOCAL_PLAYER_GET_X))
    private double exotic_worlds$playerXOnTheNet(double x) {
        return NetPose.playerX(x);
    }

    @ModifyExpressionValue(method = "isTextInMinimap",
            at = @At(value = "INVOKE", target = InjectionTargets.LOCAL_PLAYER_GET_Z))
    private double exotic_worlds$playerZOnTheNet(double z) {
        return NetPose.playerZ(z);
    }

    @WrapOperation(method = "drawGeometry",
            at = @At(value = "INVOKE",
                    target = "Ljourneymap/client/render/draw/DrawUtil;drawPolygon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
                            + "Lorg/joml/Matrix3x2fStack;DDLjava/util/List;Ljava/util/List;Ljava/util/List;"
                            + "Lnet/minecraft/client/renderer/texture/AbstractTexture;"
                            + "Ljourneymap/api/v2/client/model/ShapeProperties;)V"))
    private void exotic_worlds$polygonOnEveryCopy(GuiGraphicsExtractor graphics, Matrix3x2fStack pose, double xOffsetPixels,
            double yOffsetPixels, List<?> fillPoints, List<?> strokePoints, List<?> texturePoints, AbstractTexture texture,
            ShapeProperties properties, Operation<Void> original) {
        for (double[] copy : ((OverlayCopies) (Object) this).exotic_worlds$getCopies()) {
            original.call(graphics, pose, xOffsetPixels + copy[0], yOffsetPixels + copy[1], fillPoints, strokePoints,
                    texturePoints, texture, properties);
        }
    }
}
