package com.exoticworlds.compat.apprenticecodex;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.fold.transform.DeckTransformation;

import jp.aquafactory.apprenticecodex.utility.RaycastTools.TargetResult;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TargetResultFold {
    public static TargetResult intoBounds(Level level, TargetResult result) {
        BlockPos block = result.hitBlock();
        if (block == null) {
            return result;
        }

        DeckTransformation shift = WorldLoopAttachments.getFold(level).foldTransformation(Vec3.atCenterOf(block));
        if (shift.isIdentity()) {
            return result;
        }

        return new TargetResult(result.hitType(), shift.apply(result.hitPosition()), result.hitEntity(),
                shift.apply(block));
    }

    private TargetResultFold() {
    }
}
