package com.exoticworlds.compat.apprenticecodex.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "jp.aquafactory.apprenticecodex.item.curios.spellcastparryingring.SpellCastParryingRingDefenseLogic",
        remap = false)
public abstract class SpellCastParryingRingDefenseLogicMixin {
    @ModifyExpressionValue(method = "resolveIncomingOrigin",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_GET_BOUNDING_BOX))
    private static AABB exotic_worlds$sourceBoxBesideDefender(AABB source,
            @Local(argsOnly = true) LivingEntity defender) {
        return FoldedBoxQuery.toward(defender, defender.getBoundingBox().getCenter(), source);
    }

    @ModifyExpressionValue(method = "resolveIncomingOrigin",
            at = @At(value = "INVOKE", target = InjectionTargets.DAMAGE_SOURCE_GET_SOURCE_POSITION))
    private static @Nullable Vec3 exotic_worlds$sourcePositionBesideDefender(@Nullable Vec3 position,
            @Local(argsOnly = true) LivingEntity defender) {
        return position == null ? null : SeamRange.toward(defender, defender.getBoundingBox().getCenter(), position);
    }
}
