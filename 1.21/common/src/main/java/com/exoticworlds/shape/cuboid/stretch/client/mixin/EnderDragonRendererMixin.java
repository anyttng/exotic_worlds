package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.StretchedEntities;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;

@Mixin(EnderDragonRenderer.class)
public class EnderDragonRendererMixin {
    @Unique
    private static final String RENDER = "render(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;FF"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @ModifyExpressionValue(
            method = RENDER,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;getX()D"))
    private double exotic_worlds$healFromDrawnCrystalX(double x, EnderDragon dragon, float yaw, float partialTicks) {
        return x + exotic_worlds$linkShift(dragon, partialTicks).x;
    }

    @ModifyExpressionValue(
            method = RENDER,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EndCrystal;getZ()D"))
    private double exotic_worlds$healFromDrawnCrystalZ(double z, EnderDragon dragon, float yaw, float partialTicks) {
        return z + exotic_worlds$linkShift(dragon, partialTicks).z;
    }

    @Unique
    private static Vec3 exotic_worlds$linkShift(EnderDragon dragon, float partialTicks) {
        EndCrystal crystal = dragon.nearestCrystal;
        if (crystal == null) {
            return Vec3.ZERO;
        }

        Vec3 end = crystal.position();
        return StretchedEntities.linkEnd(StretchedEntities.placeOf(dragon, partialTicks),
                StretchedEntities.placeOf(crystal, partialTicks), end).subtract(end);
    }
}
