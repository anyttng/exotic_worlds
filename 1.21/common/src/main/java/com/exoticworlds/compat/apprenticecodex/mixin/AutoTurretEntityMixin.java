package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.apprenticecodex.FirearmAimSeat;
import com.exoticworlds.compat.apprenticecodex.SyncedPositionSeat;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.autoturret.AutoTurretEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = AutoTurretEntity.class, remap = false)
public abstract class AutoTurretEntityMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "NEW", target = InjectionTargets.VEC3_NEW, ordinal = 1))
    private Vec3 exotic_worlds$seatHitBesideTurret(Vec3 synced) {
        return SyncedPositionSeat.besideEntity((Entity) (Object) this, synced);
    }

    @ModifyExpressionValue(method = "tickOnServer",
            at = @At(value = "INVOKE", target = InjectionTargets.ENTITY_POSITION))
    private Vec3 exotic_worlds$seatTargetBesideTurret(Vec3 target) {
        return FirearmAimSeat.besideWeapon((Entity) (Object) this, target);
    }

    @ModifyVariable(method = "setAnchorPos", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private BlockPos exotic_worlds$foldAnchor(BlockPos anchor) {
        return WorldLoopAttachments.getFold(((Entity) (Object) this).level()).fold(anchor);
    }
}
