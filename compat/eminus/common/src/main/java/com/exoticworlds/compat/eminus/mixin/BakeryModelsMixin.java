package com.exoticworlds.compat.eminus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.eminus.mesh.model.BakeryModels;
import com.exoticworlds.compat.eminus.CellFold;
import com.exoticworlds.compat.eminus.CellFoldHolder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(BakeryModels.class)
public class BakeryModelsMixin implements CellFoldHolder {
    @Unique
    private volatile CellFold exotic_worlds$fold = CellFold.NONE;

    @Override
    public CellFold exotic_worlds$getFold() {
        return exotic_worlds$fold;
    }

    @Override
    public void exotic_worlds$setFold(CellFold fold) {
        exotic_worlds$fold = fold;
    }

    @WrapOperation(method = "offset", at = @At(value = "INVOKE", target = "Lcom/eminus/mesh/quad/QuadOffset;of"))
    private int exotic_worlds$offsetFromTheStoredBlock(BlockState state, int blockX, int blockY, int blockZ,
            Operation<Integer> original) {
        CellFold fold = exotic_worlds$fold;
        if (!fold.isRepeating() || !state.hasOffsetFunction()) {
            return original.call(state, blockX, blockY, blockZ);
        }

        long stored = fold.foldBlock(BlockPos.asLong(blockX, blockY, blockZ));
        return original.call(state, BlockPos.getX(stored), blockY, BlockPos.getZ(stored));
    }
}
