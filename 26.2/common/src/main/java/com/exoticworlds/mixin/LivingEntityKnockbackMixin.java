package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.engine.seam.SeamAim;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(LivingEntity.class)
public class LivingEntityKnockbackMixin {
    @WrapMethod(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V")
    private void exotic_worlds$knockbackThroughSeam(double power, double xd, double zd, DamageSource source, float damage,
            boolean comesFromEffect, Operation<Void> original) {
        Vec3 direction = SeamAim.foldDelta((LivingEntity) (Object) this, xd, zd);
        original.call(power, direction.x, direction.z, source, damage, comesFromEffect);
    }
}
