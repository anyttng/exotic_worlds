package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.core.fold.WorldLoopAttachments;

import jp.aquafactory.apprenticecodex.spell.heavenlyfist.HeavenlyFistFistEntity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

@Mixin(value = HeavenlyFistFistEntity.class, remap = false)
public abstract class HeavenlyFistFistEntityMixin {
    @ModifyVariable(method = "setLockedCenter", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Vec3 exotic_worlds$foldLockedCenter(Vec3 center) {
        return WorldLoopAttachments.getFold(((Entity) (Object) this).level()).fold(center);
    }
}
