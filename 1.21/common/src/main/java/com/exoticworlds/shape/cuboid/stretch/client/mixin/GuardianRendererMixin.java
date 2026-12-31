package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.StretchedEntities;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.renderer.entity.GuardianRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.phys.Vec3;

@Mixin(GuardianRenderer.class)
public class GuardianRendererMixin {
    @ModifyExpressionValue(
            method = "render(Lnet/minecraft/world/entity/monster/Guardian;FFLcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", ordinal = 0,
                    target = "Lnet/minecraft/client/renderer/entity/GuardianRenderer;getPosition("
                            + "Lnet/minecraft/world/entity/LivingEntity;DF)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 exotic_worlds$aimAtDrawnTarget(Vec3 end, Guardian guardian, float yaw, float partialTicks) {
        LivingEntity target = guardian.getActiveAttackTarget();
        return target == null ? end
                : StretchedEntities.linkEnd(StretchedEntities.placeOf(guardian, partialTicks),
                        StretchedEntities.placeOf(target, partialTicks), end);
    }
}
