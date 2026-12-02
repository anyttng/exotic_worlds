package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.illuminatestellar.IlluminateStellarStarEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = IlluminateStellarStarEntity.class, remap = false)
public abstract class IlluminateStellarStarEntityMixin {
    @ModifyExpressionValue(method = {"startLaunchPhase", "updateLaunchDirection", "tryUseFallbackTarget"},
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.RAYCAST_TOOLS_GET_ENTITY_TARGET_POSITION))
    private Vec3 exotic_worlds$seatTargetBesideStar(Vec3 target) {
        Entity star = (Entity) (Object) this;
        return SeamRange.toward(star, star.position(), target);
    }

    @ModifyExpressionValue(method = "lambda$pickLaunchTarget$1",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.RAYCAST_TOOLS_GET_ENTITY_TARGET_POSITION))
    private Vec3 exotic_worlds$seatCandidateBesideOwnerEye(Vec3 target,
            @Local(argsOnly = true, ordinal = 0) Vec3 origin) {
        return SeamRange.toward((Entity) (Object) this, origin, target);
    }
}
