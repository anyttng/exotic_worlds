package com.exoticworlds.compat.create.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.content.kinetics.gantry.GantryShaftBlock;
import com.exoticworlds.InjectionTargets;
import com.exoticworlds.compat.create.CreateWalkClosure;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(value = GantryShaftBlock.class, remap = false)
public abstract class GantryShaftBlockMixin {
    @WrapOperation(method = "neighborChanged", at = @At(value = "INVOKE",
            target = InjectionTargets.LEVEL_GET_BLOCK_STATE,
            ordinal = 0))
    private BlockState exotic_worlds$closeTheRing(Level world, BlockPos pos, Operation<BlockState> original,
            @Share("walkClosure") LocalRef<CreateWalkClosure> closureRef,
            @Share("walkClosureResolved") LocalBooleanRef resolved) {
        return CreateWalkClosure.isClosingAt(world, pos, closureRef, resolved) ? Blocks.AIR.defaultBlockState()
                : original.call(world, pos);
    }
}
