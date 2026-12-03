package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.core.fold.WorldLoopAttachments;

import jp.aquafactory.apprenticecodex.spell.healingbloom.HealingBloomEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

@Mixin(value = HealingBloomEntity.class, remap = false)
public abstract class HealingBloomEntityMixin {
    @Shadow
    private BlockPos anchorPos;

    @ModifyVariable(method = "setAnchorPos", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private BlockPos exotic_worlds$foldAnchor(BlockPos anchor) {
        return WorldLoopAttachments.getFold(((Entity) (Object) this).level()).fold(anchor);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void exotic_worlds$foldLoadedAnchor(CompoundTag tag, CallbackInfo ci) {
        this.anchorPos = WorldLoopAttachments.getFold(((Entity) (Object) this).level()).fold(this.anchorPos);
    }
}
