package com.exoticworlds.compat.railways.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.railwayteam.railways.content.conductor.whistle.ConductorWhistleItem;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.UseOnContext;

@Mixin(ConductorWhistleItem.class)
public class ConductorWhistleItemMixin {
    @WrapOperation(method = "useOn",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/core/BlockPos;toShortString()Ljava/lang/String;"))
    private String exotic_worlds$nameStationByPlacedFlag(BlockPos flag, Operation<String> original,
            @Local(argsOnly = true) UseOnContext context) {
        return original.call(WorldLoopAttachments.getFold(context.getLevel()).fold(flag));
    }
}
