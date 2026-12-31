package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.StretchedEntities;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(EntityRenderer.class)
public class LeashRendererMixin {
    @ModifyExpressionValue(
            method = "renderLeash",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;getRopeHoldPosition(F)"
                            + "Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 exotic_worlds$tieToDrawnHolder(Vec3 end, Entity entity, float partialTicks, PoseStack poseStack,
            MultiBufferSource buffers, Entity holder) {
        return StretchedEntities.linkEnd(StretchedEntities.placeOf(entity, partialTicks),
                StretchedEntities.placeOf(holder, partialTicks), end);
    }
}
