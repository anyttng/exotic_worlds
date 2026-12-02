package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.apprenticecodex.ApprenticeCodexInjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.magicspear.MagicSpearMissileEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = MagicSpearMissileEntity.class, remap = false)
public abstract class MagicSpearMissileEntityMixin {
    @ModifyExpressionValue(method = "tickBoost",
            at = @At(value = "INVOKE", target = ApprenticeCodexInjectionTargets.RAYCAST_TOOLS_GET_ENTITY_TARGET_POSITION))
    private Vec3 exotic_worlds$seatTargetBesideSpear(Vec3 target) {
        Entity spear = (Entity) (Object) this;
        return SeamRange.toward(spear, spear.position(), target);
    }
}
