package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.compat.epicfight.EpicFightSmashcastScepterCompat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(value = EpicFightSmashcastScepterCompat.class, remap = false)
public abstract class EpicFightSmashcastScepterCompatMixin {
    @ModifyExpressionValue(method = "resolveWindLeapDirection",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_POSITION))
    private static Vec3 exotic_worlds$leapTargetBesidePlayer(Vec3 target, @Local ServerPlayer player) {
        return SeamRange.toward(player, player.position(), target);
    }

    @ModifyExpressionValue(method = "lambda$findNearestWindLeapTarget$5",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$candidateBoxBesidePlayer(AABB candidate,
            @Local(argsOnly = true) ServerPlayer player) {
        return FoldedBoxQuery.toward(player, player.getBoundingBox().getCenter(), candidate);
    }

    @ModifyExpressionValue(method = "lambda$findNearestWindLeapTarget$6",
            at = @At(value = "INVOKE", target = InjectionTargets.LIVING_ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$candidateBoxNearestPlayer(AABB candidate,
            @Local(argsOnly = true) ServerPlayer player) {
        return FoldedBoxQuery.toward(player, player.position(), candidate);
    }
}
