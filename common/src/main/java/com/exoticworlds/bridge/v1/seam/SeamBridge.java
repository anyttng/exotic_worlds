package com.exoticworlds.bridge.v1.seam;

import java.util.OptionalDouble;

import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.seam.circumnavigation.SeamTravel;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;

public final class SeamBridge {

    public static OptionalDouble travelOf(ServerPlayer player, Direction.Axis axis) {
        if (axis == Direction.Axis.Y) {
            return OptionalDouble.empty();
        }

        PeriodicFold fold = PeriodicFold.of(WorldLoopAttachments.getWrappedFold(player.level()));
        if (fold == null || !fold.isLooped(axis)) {
            return OptionalDouble.empty();
        }

        return OptionalDouble.of(
                SeamTravel.of(player).getProgressIn(player.level().dimension()).on(axis));
    }

    private SeamBridge() {
    }
}
