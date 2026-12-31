package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;
import com.exoticworlds.shape.cuboid.stretch.client.PlacedRenderState;
import com.exoticworlds.shape.cuboid.stretch.client.StretchedEntities;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

@Mixin(LevelRenderer.class)
public class SubmitEntitiesMixin {
    @WrapOperation(
            method = "submitEntities",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;submit("
                            + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
                            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDD"
                            + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/SubmitNodeCollector;)V"))
    private void exotic_worlds$submitAtDrawnPlace(EntityRenderDispatcher dispatcher, EntityRenderState state,
            CameraRenderState camera, double x, double y, double z, PoseStack poseStack, SubmitNodeCollector output,
            Operation<Void> original) {
        DrawnPlace place = ((PlacedRenderState) state).exotic_worlds$getDrawnPlace();
        if (place == null) {
            original.call(dispatcher, state, camera, x, y, z, poseStack, output);
            return;
        }

        Vec3 drawn = place.toPicture(new Vec3(state.x, state.y, state.z));
        double drawnX = x + drawn.x - state.x;
        double drawnZ = z + drawn.z - state.z;
        Quaternionf orientation = camera.orientation;
        poseStack.pushPose();
        poseStack.rotateAround(StretchedEntities.poseTurn(place), (float) drawnX, (float) y, (float) drawnZ);
        camera.orientation = StretchedEntities.cameraSeenFrom(place, orientation);
        try {
            original.call(dispatcher, state, camera, drawnX, y, drawnZ, poseStack, output);
        } finally {
            camera.orientation = orientation;
            poseStack.popPose();
        }
    }
}
