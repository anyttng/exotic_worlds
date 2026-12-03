package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.entity.ai.behavior.StrollToPoiList;
import net.minecraft.world.entity.npc.Villager;

@Mixin(StrollToPoiList.class)
public class StrollToPoiListMixin {
    @WrapOperation(
            method = "*",
            require = 1,
            at = @At(value = "INVOKE",
                    target = InjectionTargets.BLOCK_POS_CLOSER_TO_CENTER_THAN))
    private static boolean exotic_worlds$anchorTetherThroughSeam(BlockPos anchorPos, Position bodyPosition, double distanceBlocks,
            Operation<Boolean> original, @Local(argsOnly = true) Villager body) {
        return original.call(anchorPos, SeamRange.towardCenterOf(body, anchorPos, bodyPosition), distanceBlocks);
    }
}
