package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.core.fold.WorldLoopAttachments;

import jp.aquafactory.apprenticecodex.spell.totemofpermafrost.TotemOfPermafrostTotemEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

@Mixin(value = TotemOfPermafrostTotemEntity.class, remap = false)
public abstract class TotemOfPermafrostTotemEntityMixin {
    @ModifyVariable(method = "setAnchorPos", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private BlockPos exotic_worlds$foldAnchor(BlockPos anchor) {
        return WorldLoopAttachments.getFold(((Entity) (Object) this).level()).fold(anchor);
    }
}
