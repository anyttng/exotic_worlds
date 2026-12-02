package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.item.manaforceblade.ManaForceBladeGuardLogic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = ManaForceBladeGuardLogic.class, remap = false)
public abstract class ManaForceBladeGuardLogicMixin {
    @ModifyExpressionValue(method = "resolveMeleeSparkPosition",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$sourceBoxBesidePlayer(AABB source, @Local(argsOnly = true) ServerPlayer player) {
        return FoldedBoxQuery.toward(player, player.getBoundingBox().getCenter(), source);
    }

    @ModifyExpressionValue(method = "applyMeleeCounter",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_POSITION))
    private static Vec3 exotic_worlds$sourceBesidePlayer(Vec3 source, @Local(argsOnly = true) ServerPlayer player) {
        return SeamRange.toward(player, player.position(), source);
    }
}
