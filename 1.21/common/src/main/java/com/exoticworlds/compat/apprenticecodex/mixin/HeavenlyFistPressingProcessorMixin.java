package com.exoticworlds.compat.apprenticecodex.mixin;

import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.engine.seam.SeamRange;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

@Mixin(targets = "jp.aquafactory.apprenticecodex.spell.heavenlyfist.HeavenlyFistPressingProcessor", remap = false)
public abstract class HeavenlyFistPressingProcessorMixin {
    @ModifyExpressionValue(method = "lambda$processItems$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private static BlockPos exotic_worlds$seatItemBesidePressTargets(BlockPos block,
            @Local(argsOnly = true) Set<BlockPos> targets, @Local(argsOnly = true) ItemEntity item) {
        return targets.isEmpty() ? block : SeamRange.toward(item, targets.iterator().next(), block);
    }

    @ModifyExpressionValue(method = "lambda$processItems$1",
            at = @At(value = "INVOKE", target = InjectionTargets.ITEM_ENTITY_POSITION))
    private static Vec3 exotic_worlds$seatItemBesideCenter(Vec3 position, @Local(argsOnly = true) Vec3 center,
            @Local(argsOnly = true) ItemEntity item) {
        return SeamRange.toward(item, center, position);
    }
}
