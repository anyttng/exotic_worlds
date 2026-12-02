package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamSteering;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.companiontrunk.CompanionTrunkEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = CompanionTrunkEntity.class, remap = false)
public abstract class CompanionTrunkEntityMixin {
    @ModifyExpressionValue(method = "tickFollowOwner",
            at = @At(value = "INVOKE", target = InjectionTargets.PLAYER_POSITION))
    private Vec3 exotic_worlds$ownerBesideTrunk(Vec3 owner) {
        return SeamSteering.nearestCopy((Entity) (Object) this, owner);
    }
}
