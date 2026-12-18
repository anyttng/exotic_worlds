package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

@Mixin(targets = "jp.aquafactory.apprenticecodex.compat.create.CreateToolboxLinearBuildBridgeImpl", remap = false)
public abstract class CreateToolboxLinearBuildBridgeImplMixin {
    @ModifyExpressionValue(method = "addPlacedToolboxSourcesByBlockEntityScan",
            at = @At(value = "INVOKE", target = InjectionTargets.BLOCK_POS_IMMUTABLE))
    private static BlockPos exotic_worlds$foldScannedToolboxKey(BlockPos scanned,
            @Local(argsOnly = true) ServerPlayer player) {
        return WorldLoopAttachments.getFold(player.level()).fold(scanned);
    }
}
