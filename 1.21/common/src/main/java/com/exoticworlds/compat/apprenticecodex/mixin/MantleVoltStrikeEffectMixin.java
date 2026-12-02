package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.effect.MantleVoltStrikeEffect;
import jp.aquafactory.apprenticecodex.item.curios.shootingstarmantle.MantleElementalDash;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

@Mixin(value = MantleVoltStrikeEffect.class, remap = false)
public abstract class MantleVoltStrikeEffectMixin {
    @WrapOperation(method = "impact", at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_POSITION))
    private static Vec3 exotic_worlds$targetBesideBlast(Entity target, Operation<Vec3> original,
            @Local(name = "blast") Vec3 blast) {
        return SeamRange.toward(target, blast, original.call(target));
    }

    @WrapOperation(method = "applyEffectTick", at = @At(value = "INVOKE",
            target = "Ljp/aquafactory/apprenticecodex/item/curios/shootingstarmantle/MantleElementalDash;"
                    + "takeContactPosition(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 exotic_worlds$contactBesidePlayer(MantleElementalDash dash, Player player, Operation<Vec3> original) {
        return SeamRange.toward(player, player.position(), original.call(dash, player));
    }
}
