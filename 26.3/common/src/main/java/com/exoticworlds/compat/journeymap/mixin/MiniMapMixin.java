package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.journeymap.NetPose;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "journeymap.client.ui.minimap.MiniMap", remap = false)
public abstract class MiniMapMixin {
    private static final String DRAW_MAP = "drawMap(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Z)V";

    @ModifyExpressionValue(method = DRAW_MAP, at = @At(value = "INVOKE", target = InjectionTargets.CAMERA_POSITION))
    private Vec3 exotic_worlds$cameraOnTheNet(Vec3 camera) {
        return NetPose.position(camera);
    }

    @ModifyExpressionValue(method = DRAW_MAP, at = @At(value = "INVOKE", target = InjectionTargets.CAMERA_Y_ROT))
    private float exotic_worlds$cameraYawOnTheNet(float yaw) {
        return NetPose.cameraYaw(yaw);
    }

    @ModifyExpressionValue(method = "initGridRenderer",
            at = @At(value = "INVOKE", target = InjectionTargets.CAMERA_BLOCK_POSITION))
    private BlockPos exotic_worlds$firstCenterOnTheNet(BlockPos camera) {
        return NetPose.blockPosition(camera);
    }

    @ModifyExpressionValue(method = "getLocation", at = @At(value = "INVOKE", target = InjectionTargets.LOCAL_PLAYER_GET_X))
    private double exotic_worlds$playerXOnTheNet(double x) {
        return NetPose.playerX(x);
    }

    @ModifyExpressionValue(method = "getLocation", at = @At(value = "INVOKE", target = InjectionTargets.LOCAL_PLAYER_GET_Z))
    private double exotic_worlds$playerZOnTheNet(double z) {
        return NetPose.playerZ(z);
    }
}
