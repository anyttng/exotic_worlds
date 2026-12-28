package com.exoticworlds.compat.loconautics.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.sable.SableInjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.content.steelcable.SteelCableItem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

@Mixin(value = SteelCableItem.class, remap = false)
public abstract class SteelCableItemMixin {
    @ModifyExpressionValue(method = "createSteelCable",
            at = @At(value = "INVOKE", ordinal = 1, target = SableInjectionTargets.PROJECT_OUT_OF_SUB_LEVEL))
    private Vec3 exotic_worlds$secondEndNearestToFirst(Vec3 second, @Local(argsOnly = true) ServerLevel level,
            @Local(ordinal = 2) Vec3 first) {
        return NearestCopy.toward(WorldLoopAttachments.getWrappedFold(level), first, second);
    }
}
