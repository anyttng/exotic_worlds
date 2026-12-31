package com.exoticworlds.compat.journeymap.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.journeymap.NetPose;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

@Mixin(targets = "journeymap.client.render.draw.DrawEntityStep", remap = false)
public abstract class DrawEntityStepMixin {
    private static final String DRAW = "draw(Lnet/minecraft/client/gui/GuiGraphicsExtractor;DDLjourneymap/client/render/map/Renderer;DD)V";

    @ModifyExpressionValue(method = DRAW, at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_X))
    private double exotic_worlds$xOnTheNet(double x, @Local LivingEntity entity) {
        return NetPose.entityX(entity, x);
    }

    @ModifyExpressionValue(method = DRAW, at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_Z))
    private double exotic_worlds$zOnTheNet(double z, @Local LivingEntity entity) {
        return NetPose.entityZ(entity, z);
    }

    @ModifyExpressionValue(method = DRAW, at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_Y_ROT))
    private float exotic_worlds$headingOnTheNet(float yaw, @Local LivingEntity entity) {
        return NetPose.entityYaw(entity, yaw);
    }

    @WrapOperation(method = "drawOffscreen(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/awt/geom/Point2D;"
            + "Ljourneymap/client/render/map/Renderer;DZ)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getYRot()F"))
    private float exotic_worlds$offscreenHeadingOnTheNet(Player player, Operation<Float> original) {
        return NetPose.entityYaw(player, original.call(player));
    }
}
