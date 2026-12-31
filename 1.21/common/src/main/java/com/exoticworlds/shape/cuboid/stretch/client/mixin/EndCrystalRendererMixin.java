package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.StretchedEntities;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.renderer.entity.EndCrystalRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;

@Mixin(EndCrystalRenderer.class)
public class EndCrystalRendererMixin {
    @Unique
    private static final String RENDER = "render(Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;FF"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @ModifyExpressionValue(
            method = RENDER,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;getX()D"))
    private double exotic_worlds$aimAtDrawnTargetX(double x, EndCrystal crystal, float yaw, float partialTicks) {
        return x - exotic_worlds$linkShift(crystal, partialTicks).x;
    }

    @ModifyExpressionValue(
            method = RENDER,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;getZ()D"))
    private double exotic_worlds$aimAtDrawnTargetZ(double z, EndCrystal crystal, float yaw, float partialTicks) {
        return z - exotic_worlds$linkShift(crystal, partialTicks).z;
    }

    @Unique
    private static Vec3 exotic_worlds$linkShift(EndCrystal crystal, float partialTicks) {
        BlockPos target = crystal.getBeamTarget();
        if (target == null) {
            return Vec3.ZERO;
        }

        Vec3 end = Vec3.atCenterOf(target);
        return StretchedEntities.linkEnd(StretchedEntities.placeOf(crystal, partialTicks),
                StretchedEntities.placeAt(end), end).subtract(end);
    }
}
