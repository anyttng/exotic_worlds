package com.exoticworlds.compat.mekanism;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.FoldedBoxQuery;
import com.exoticworlds.engine.fold.NearestCopy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MekanismSeam {
    private static final long NO_POSITION = Long.MAX_VALUE;

    public static long fold(@Nullable Level level, long pos) {
        return pos == NO_POSITION ? pos : WorldLoopAttachments.getFoldOfReader(level).foldBlockNode(pos);
    }

    public static BlockPos fold(@Nullable Level level, BlockPos pos) {
        return WorldLoopAttachments.getFoldOfReader(level).fold(pos);
    }

    public static long nearestCopy(@Nullable Level level, long anchor, long target) {
        if (anchor == NO_POSITION || target == NO_POSITION) {
            return target;
        }

        return WorldLoopAttachments.getFoldOfReader(level)
                .nearestCopy(BlockPos.of(anchor), BlockPos.of(target)).asLong();
    }

    public static BlockPos nearestCopy(@Nullable Level level, BlockPos anchor, BlockPos target) {
        return WorldLoopAttachments.getFoldOfReader(level).nearestCopy(anchor, target);
    }

    public static AABB nearestCopy(@Nullable Level level, Vec3 anchor, AABB box) {
        return FoldedBoxQuery.toward(WorldLoopAttachments.getFoldOfReader(level), anchor, box);
    }

    public static Vec3 stopOnAxis(@Nullable Level level, Vec3 origin, Direction.Axis axis, Vec3 entity) {
        return stopOnAxis(WorldLoopAttachments.getFoldOfReader(level), origin, axis, entity);
    }

    static Vec3 stopOnAxis(WorldFold fold, Vec3 origin, Direction.Axis axis, Vec3 entity) {
        return origin.with(axis, NearestCopy.toward(fold, axis, origin, entity));
    }

    private MekanismSeam() {
    }
}
