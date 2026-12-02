package com.exoticworlds.engine.seam;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.RegionLevelSource;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;

public final class BlockOffsetSeed {
    public static BlockPos seedPosition(@Nullable BlockGetter getter, BlockPos pos) {
        return getFold(getter).fold(pos);
    }

    public static Vec3 inCopyFrame(@Nullable BlockGetter getter, BlockPos pos, Vec3 canonicalOffset) {
        return inCopyFrame(getFold(getter), pos, canonicalOffset);
    }

    static Vec3 inCopyFrame(WorldFold fold, BlockPos pos, Vec3 canonicalOffset) {
        if (fold.isPreservingLocalIndices()) {
            return canonicalOffset;
        }

        return fold.foldOriented(pos).orientation().inverse().applyToDelta(canonicalOffset);
    }

    private static WorldFold getFold(@Nullable BlockGetter getter) {
        if (getter instanceof LevelReader reader) {
            return WorldLoopAttachments.getFoldOfReader(reader);
        }

        if (getter instanceof RegionLevelSource region) {
            return WorldLoopAttachments.getFoldOfReader(region.exotic_worlds$getRegionLevel());
        }

        return WorldFolds.NOOP;
    }

    private BlockOffsetSeed() {
    }
}
