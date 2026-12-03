package com.exoticworlds.compat.apprenticecodex.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.apprenticecodex.FirearmAimSeat;
import com.exoticworlds.compat.apprenticecodex.SyncedPositionSeat;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import jp.aquafactory.apprenticecodex.spell.silentassassin.SilentAssassinRifleEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SilentAssassinRifleEntity.class, remap = false)
public abstract class SilentAssassinRifleEntityMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "NEW", target = InjectionTargets.VEC3_NEW))
    private Vec3 exotic_worlds$seatAimBesideRifle(Vec3 synced) {
        return SyncedPositionSeat.besideEntity((Entity) (Object) this, synced);
    }

    @ModifyExpressionValue(method = "tickOnServer", at = @At(value = "FIELD",
            target = "Ljp/aquafactory/apprenticecodex/spell/silentassassin/SilentAssassinRifleEntity;aimPosition:Lnet/minecraft/world/phys/Vec3;",
            opcode = Opcodes.GETFIELD, ordinal = 1))
    private Vec3 exotic_worlds$seatStoredAimBesideRifle(Vec3 stored) {
        return FirearmAimSeat.besideWeapon((Entity) (Object) this, stored);
    }

    @ModifyVariable(method = "fire", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Vec3 exotic_worlds$seatShotBesideRifle(Vec3 target) {
        return FirearmAimSeat.besideWeapon((Entity) (Object) this, target);
    }
}
