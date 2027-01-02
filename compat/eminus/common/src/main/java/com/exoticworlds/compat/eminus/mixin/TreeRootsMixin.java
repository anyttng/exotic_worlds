package com.exoticworlds.compat.eminus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.eminus.cell.CellFrame;
import com.eminus.cell.DetailLevel;
import com.eminus.render.tree.node.TreeRoots;
import com.eminus.session.client.ClientSession;
import com.exoticworlds.compat.eminus.CellFold;
import com.exoticworlds.compat.eminus.CellFoldHolder;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

@Mixin(targets = "com.eminus.render.tree.node.TreeRoots", remap = false)
public class TreeRootsMixin implements CellFoldHolder {
    @Unique
    private static final int MARGIN_BLOCKS = 2 * TreeRoots.MOVE_BLOCKS;

    @Shadow
    private double anchorX;

    @Shadow
    private double anchorZ;

    @Unique
    private CellFold exotic_worlds$fold = CellFold.NONE;

    @Override
    public CellFold exotic_worlds$getFold() {
        return exotic_worlds$fold;
    }

    @Override
    public void exotic_worlds$setFold(CellFold fold) {
        exotic_worlds$fold = fold;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$foldOfTheRuntime(CallbackInfo ci) {
        exotic_worlds$fold = CellFoldHolder.getFold(ClientSession.getRuntime());
    }

    @WrapMethod(method = "isInDisc")
    private boolean exotic_worlds$withinOneLap(int cellX, int cellZ, Operation<Boolean> original) {
        if (!original.call(cellX, cellZ)) {
            return false;
        }

        int minX = CellFrame.originBlockX(cellX, DetailLevel.MAX);
        int minZ = CellFrame.originBlockZ(cellZ, DetailLevel.MAX);
        int sideBlocks = DetailLevel.blocksPerCell(DetailLevel.MAX);
        return exotic_worlds$fold.isMeetingLap(minX, minZ, minX + sideBlocks, minZ + sideBlocks, anchorX, anchorZ, MARGIN_BLOCKS);
    }
}
