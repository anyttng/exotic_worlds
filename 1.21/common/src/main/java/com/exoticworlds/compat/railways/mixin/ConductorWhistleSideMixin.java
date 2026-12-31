package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.railwayteam.railways.content.conductor.whistle.ConductorWhistleItem;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

@Mixin(ConductorWhistleItem.class)
public class ConductorWhistleSideMixin {
    @ModifyExpressionValue(method = "useOn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getX()D"))
    private double exotic_worlds$playerXBesideTrack(double x, @Local(argsOnly = true) UseOnContext context) {
        return exotic_worlds$playerBesideTrack(context).x;
    }

    @ModifyExpressionValue(method = "useOn",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getZ()D"))
    private double exotic_worlds$playerZBesideTrack(double z, @Local(argsOnly = true) UseOnContext context) {
        return exotic_worlds$playerBesideTrack(context).z;
    }

    @Unique
    private static Vec3 exotic_worlds$playerBesideTrack(UseOnContext context) {
        Player player = context.getPlayer();
        return SeamRange.toward(player, Vec3.atCenterOf(context.getClickedPos()), player.position());
    }
}
