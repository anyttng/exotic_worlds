package com.exoticworlds.compat.aeronautics;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import dev.ryanhcode.sable.Sable;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class RopeSeamFrame {
    public static Vec3 seat(RopeStrandHolderBehavior owner, RopeStrandHolderBehavior target, Vec3 point) {
        Level level = owner.blockEntity.getLevel();
        WorldFold fold = WorldLoopAttachments.getWrappedFoldOfReader(level);
        if (fold == null) {
            return point;
        }

        Vec3 ownerLocal = owner.getAttachmentPoint();
        Vec3 targetLocal = target.getAttachmentPoint();
        boolean isOwnerOnSubLevel = Sable.HELPER.getContaining(level, ownerLocal) != null;
        boolean isTargetOnSubLevel = !isOwnerOnSubLevel && Sable.HELPER.getContaining(level, targetLocal) != null;
        Vec3 anchor = Sable.HELPER.projectOutOfSubLevel(level, isTargetOnSubLevel ? targetLocal : ownerLocal);
        return fold.nearestCopy(anchor, point);
    }

    private RopeSeamFrame() {
    }
}
