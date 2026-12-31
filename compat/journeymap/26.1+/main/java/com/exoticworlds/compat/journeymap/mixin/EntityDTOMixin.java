package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.journeymap.NetPose;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "journeymap.client.model.entity.EntityDTO", remap = false)
public abstract class EntityDTOMixin {
    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;position()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 exotic_worlds$positionOnTheNet(Vec3 client, @Local(argsOnly = true) LivingEntity entity) {
        return NetPose.entityPosition(entity, client);
    }

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_Y_ROT))
    private float exotic_worlds$headingOnTheNet(float yaw, @Local(argsOnly = true) LivingEntity entity) {
        return NetPose.entityYaw(entity, yaw);
    }
}
