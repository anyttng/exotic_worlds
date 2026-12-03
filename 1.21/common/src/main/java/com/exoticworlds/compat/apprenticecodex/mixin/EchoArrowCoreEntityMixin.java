package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.engine.seam.SeamRange;

import jp.aquafactory.apprenticecodex.spell.echoarrow.EchoArrowCoreEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = EchoArrowCoreEntity.class, remap = false)
public abstract class EchoArrowCoreEntityMixin {
    @ModifyVariable(method = "acceptImpact", at = @At("HEAD"), argsOnly = true)
    private Vec3 exotic_worlds$seatImpactBesideCore(Vec3 point) {
        Entity core = (Entity) (Object) this;
        return SeamRange.toward(core, core.position(), point);
    }
}
