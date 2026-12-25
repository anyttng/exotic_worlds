package com.exoticworlds.engine.seam;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.MoveCheckpoints;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class SeamMove {
    public static @Nullable SeamStep player(ServerPlayer player, MoveCheckpoints checkpoints, WorldFold fold,
            Vec3 clamped, boolean hasPosition) {
        ClientPosition mirror = ClientPosition.of(player);
        if (player.isPassenger()) {
            if (player.getRootVehicle().getControllingPassenger() != player) {
                mirror.set(player.position(), MirrorWriter.PASSENGER);
            }
            return null;
        }

        Vec3 from = player.position();
        Vec3 to = from;
        if (hasPosition) {
            mirror.set(clamped, MirrorWriter.PLAYER_MOVE);
            to = fold.nearestCopy(from, mirror.toServerFrame(fold, clamped));
        } else {
            mirror.set(from, MirrorWriter.PLAYER_TURN);
        }

        reseatCheckpoints(checkpoints, fold, to);
        return new SeamStep(from, to);
    }

    private static void reseatCheckpoints(MoveCheckpoints checkpoints, WorldFold fold, Vec3 unwrapped) {
        checkpoints.exotic_worlds$setGood(
                fold.nearestCopy(unwrapped, checkpoints.exotic_worlds$firstGood(unwrapped.y)),
                fold.nearestCopy(unwrapped, checkpoints.exotic_worlds$lastGood(unwrapped.y)));
    }

    public static SeamStep vehicle(ServerPlayer player, WorldFold fold, double clampedX, double reportedY,
            double clampedZ) {
        ClientPosition.of(player).set(new Vec3(clampedX, reportedY, clampedZ), MirrorWriter.VEHICLE_MOVE);
        Entity vehicle = player.getRootVehicle();
        return new SeamStep(vehicle.position(), besideEntity(player, fold, vehicle, clampedX, clampedZ));
    }

    public static Vec3 besideEntity(ServerPlayer player, WorldFold fold, Entity entity, double clientX,
            double clientZ) {
        return fold.nearestCopy(entity.position(),
                ClientPosition.of(player).toServerFrame(fold, new Vec3(clientX, entity.getY(), clientZ)));
    }

    public static float playerYaw(ServerPlayer player, ServerboundMovePlayerPacket packet, float yaw) {
        if (!packet.hasRotation()) {
            return yaw;
        }

        return yawFrom(player, packet.hasPosition() ? clientPointOf(packet) : null, yaw);
    }

    private static Vec3 clientPointOf(ServerboundMovePlayerPacket packet) {
        return new Vec3(packet.getX(0.0), 0.0, packet.getZ(0.0));
    }

    public static float vehicleYaw(ServerPlayer player, Vec3 clientPoint, float yaw) {
        return yawFrom(player, clientPoint, yaw);
    }

    public static float heldYaw(ServerPlayer player, float yaw) {
        return yawFrom(player, null, yaw);
    }

    private static float yawFrom(ServerPlayer player, @Nullable Vec3 clientPoint, float yaw) {
        WorldFold fold = WorldLoopAttachments.getFold(player.level());
        ClientPosition mirror = ClientPosition.of(player);
        if (fold.isPreservingLocalIndices() || !mirror.isForDimension(player.level().dimension())) {
            return yaw;
        }

        Vec3 seen = clientPoint == null ? new Vec3(mirror.getX(), 0.0, mirror.getZ()) : clientPoint;
        return serverYaw(fold, mirror, seen, yaw);
    }

    static float serverYaw(WorldFold fold, ClientPosition mirror, Vec3 clientPoint, float yaw) {
        return mirror.orientationAt(fold, clientPoint).inverse().applyToYaw(yaw);
    }

    public static void playerIntoBounds(ServerPlayer player, MoveCheckpoints checkpoints, @Nullable SeamStep step) {
        if (SeamSnap.trySnapIntoBounds(player, step)) {
            checkpoints.exotic_worlds$setGood(player.position(), player.position());
            player.serverLevel().getChunkSource().move(player);
        }
    }

    public static void vehicleIntoBounds(ServerPlayer player, MoveCheckpoints checkpoints, @Nullable SeamStep step) {
        Entity vehicle = player.getRootVehicle();
        if (vehicle != player && SeamSnap.trySnapIntoBounds(vehicle, step)) {
            checkpoints.exotic_worlds$setVehicleGood(vehicle.position(), vehicle.position());
        }
    }

    private SeamMove() {
    }
}
