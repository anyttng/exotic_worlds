package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;
import com.exoticworlds.shape.cuboid.stretch.client.EntityDrawing;
import com.exoticworlds.shape.cuboid.stretch.client.StretchedEntities;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(LevelRenderer.class)
public class RenderEntityMixin {
    @WrapOperation(
            method = "renderEntity",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;render("
                            + "Lnet/minecraft/world/entity/Entity;DDDFFLcom/mojang/blaze3d/vertex/PoseStack;"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void exotic_worlds$renderAtDrawnPlace(EntityRenderDispatcher dispatcher, Entity entity, double x, double y,
            double z, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light,
            Operation<Void> original) {
        DrawnPlace place = StretchedEntities.placeOf(entity, partialTicks);
        if (place == null) {
            original.call(dispatcher, entity, x, y, z, yaw, partialTicks, poseStack, buffers, light);
            return;
        }

        Vec3 ground = entity.getPosition(partialTicks);
        Vec3 drawn = place.toPicture(ground);
        double drawnX = x + drawn.x - ground.x;
        double drawnZ = z + drawn.z - ground.z;
        poseStack.pushPose();
        poseStack.rotateAround(StretchedEntities.poseTurn(place), (float) drawnX, (float) y, (float) drawnZ);
        Quaternionf orientation = EntityDrawing.begin(dispatcher, place);
        try {
            original.call(dispatcher, entity, drawnX, y, drawnZ, yaw, partialTicks, poseStack, buffers, light);
        } finally {
            EntityDrawing.end(dispatcher, orientation);
            poseStack.popPose();
        }
    }
}
