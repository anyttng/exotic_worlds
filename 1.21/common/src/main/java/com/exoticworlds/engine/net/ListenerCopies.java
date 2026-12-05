package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.seam.PlayerCameras;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class ListenerCopies {
    public static List<Vec3> nearestTo(WorldFold fold, Iterable<ServerPlayer> players, Predicate<ServerPlayer> listening,
            Vec3 source) {
        List<Vec3> copies = new ArrayList<>(1);
        for (ServerPlayer player : players) {
            if (!listening.test(player)) {
                continue;
            }

            Vec3 copy = fold.nearestCopy(PlayerCameras.getCamera(player).position(), source);
            if (!copies.contains(copy)) {
                copies.add(copy);
            }
        }

        return copies.isEmpty() ? List.of(source) : copies;
    }

    public static List<BlockPos> nearestTo(WorldFold fold, Iterable<ServerPlayer> players, Predicate<ServerPlayer> listening,
            BlockPos source) {
        List<BlockPos> copies = new ArrayList<>(1);
        for (ServerPlayer player : players) {
            if (!listening.test(player)) {
                continue;
            }

            BlockPos copy = fold.nearestCopy(player.blockPosition(), source);
            if (!copies.contains(copy)) {
                copies.add(copy);
            }
        }

        return copies.isEmpty() ? List.of(source) : copies;
    }

    private ListenerCopies() {
    }
}
