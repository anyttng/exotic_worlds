package com.exoticworlds.compat.create;

import java.util.Comparator;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.FoldedOrder;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;

public final class NearestToolboxSeat {
    public static Predicate<BlockPos> seatFilter(Predicate<BlockPos> original, LevelAccessor world, Player player) {
        WorldFold fold = getServerFold(world);
        if (fold == null) {
            return original;
        }

        BlockPos ref = player.blockPosition();
        return toolbox -> original.test(fold.nearestCopy(ref, toolbox));
    }

    public static Comparator<BlockPos> seatOrder(Comparator<BlockPos> original, LevelAccessor world, Player player) {
        WorldFold fold = getServerFold(world);
        if (fold == null) {
            return original;
        }

        return FoldedOrder.around(original, fold, player.blockPosition());
    }

    private static @Nullable WorldFold getServerFold(LevelAccessor world) {
        return world instanceof ServerLevel level ? WorldLoopAttachments.getWrappedFold(level) : null;
    }

    private NearestToolboxSeat() {
    }
}
