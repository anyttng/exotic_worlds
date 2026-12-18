package com.exoticworlds.compat.journeymap.mixin;

import java.awt.geom.Point2D;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.journeymap.NetPose;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.journeymap.JourneyMapFold;

import journeymap.client.render.map.MapRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "journeymap.client.ui.fullscreen.Fullscreen", remap = false)
public abstract class FullscreenMixin {
    @ModifyExpressionValue(method = "drawMap", at = @At(value = "INVOKE", target = InjectionTargets.CAMERA_POSITION))
    private Vec3 exotic_worlds$cameraOnTheNet(Vec3 camera) {
        return NetPose.position(camera);
    }

    @WrapOperation(method = "drawMap", at = @At(value = "INVOKE", target = InjectionTargets.CAMERA_Y_ROT))
    private float exotic_worlds$cameraYawOnTheNet(Camera camera, Operation<Float> original) {
        return NetPose.yaw(camera.position(), original.call(camera));
    }

    @ModifyExpressionValue(method = "refreshState", at = @At(value = "INVOKE", target = InjectionTargets.LOCAL_PLAYER_GET_X))
    private double exotic_worlds$playerXOnTheNet(double x) {
        return NetPose.playerX(x);
    }

    @ModifyExpressionValue(method = "refreshState", at = @At(value = "INVOKE", target = InjectionTargets.LOCAL_PLAYER_GET_Z))
    private double exotic_worlds$playerZOnTheNet(double z) {
        return NetPose.playerZ(z);
    }

    @Shadow(remap = false)
    @Final
    private static MapRenderer mapRenderer;

    @ModifyVariable(method = "setZoom(I)V", at = @At("HEAD"), argsOnly = true)
    private int exotic_worlds$keepSingleZoomOnTheLevels(int zoom) {
        if (MapCopies.of(ClientFolds.getCurrent()) != MapCopies.SINGLE) {
            return zoom;
        }

        return Math.max(Integer.highestOneBit(zoom), JourneyMapFold.fullscreenZoomFloor());
    }

    @ModifyReturnValue(method = "getMouseDrag", at = @At("RETURN"))
    private Point2D.Double exotic_worlds$stopDragAtTheEdge(Point2D.Double drag) {
        if (MapCopies.of(ClientFolds.getCurrent()) != MapCopies.SINGLE || !JourneyMapFold.isActive()) {
            return drag;
        }

        Window window = Minecraft.getInstance().getWindow();
        int zoom = mapRenderer.getZoom();
        return new Point2D.Double(
                -JourneyMapFold.clampedMove(Direction.Axis.X, mapRenderer.getCenterBlockX(), -drag.getX(), zoom,
                        window.getWidth()),
                -JourneyMapFold.clampedMove(Direction.Axis.Z, mapRenderer.getCenterBlockZ(), -drag.getY(), zoom,
                        window.getHeight()));
    }
}
