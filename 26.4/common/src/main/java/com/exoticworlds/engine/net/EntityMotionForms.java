package com.exoticworlds.engine.net;

import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.core.PositionAndRotation;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.VecDelta;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.entity.PositionStep;
import net.minecraft.world.phys.Vec3;

final class EntityMotionForms {
    static ClientboundEntityPositionSyncPacket movedSync(ClientboundEntityPositionSyncPacket packet,
            UnaryOperator<Vec3> toClient, Function<Vec3, FoldOrientation> orientationAt) {
        PositionPath clientPath = switch (packet.position()) {
            case PositionPath.Linear(Vec3 end) -> PositionPath.of(toClient.apply(end));
            case PositionPath.Stepped(Vec3 _, List<PositionStep> steps, boolean startImmediately) -> PositionPath.stepped(
                    steps.stream()
                            .map(step -> new PositionStep(toClient.apply(step.position()), step.tickOffset()))
                            .toList(),
                    startImmediately);
        };
        FoldOrientation orientation = orientationAt.apply(clientPath.endPosition());
        return new ClientboundEntityPositionSyncPacket(
                packet.id(), clientPath, orientation.applyToYaw(packet.yRot()), packet.xRot(),
                orientation.applyToYaw(packet.yHeadRot()), packet.onGround());
    }

    static ClientboundMoveVehiclePacket movedVehicle(ClientboundMoveVehiclePacket packet, UnaryOperator<Vec3> toClient,
            Function<Vec3, FoldOrientation> orientationAt) {
        PositionAndRotation movingTo = packet.movingTo();
        Vec3 clientPos = toClient.apply(movingTo.position());
        float clientYaw = orientationAt.apply(clientPos).applyToYaw(movingTo.yRot());
        return new ClientboundMoveVehiclePacket(PositionAndRotation.of(clientPos, clientYaw, movingTo.xRot()));
    }

    static Packet<?> turnedMove(ClientboundMoveEntityPacket packet, FoldOrientation orientation, byte yaw, byte pitch) {
        VecDelta delta = turnedDelta(packet.getPositionDelta(), orientation);
        return packet.hasRotation()
                ? new ClientboundMoveEntityPacket.PosRot(packet.entityId, delta, yaw, pitch, packet.isOnGround())
                : new ClientboundMoveEntityPacket.Pos(packet.entityId, delta, packet.isOnGround());
    }

    private static VecDelta turnedDelta(VecDelta delta, FoldOrientation orientation) {
        return switch (delta) {
            case VecDelta.Linear(short xa, short ya, short za) -> new VecDelta.Linear(
                    EntityPacketTurns.turnedX(xa, za, orientation), ya, EntityPacketTurns.turnedZ(xa, za, orientation));
            case VecDelta.Stepped(var steps, boolean startImmediately) -> new VecDelta.Stepped(
                    steps.stream()
                            .map(step -> new VecDelta.Stepped.DeltaStep(
                                    EntityPacketTurns.turnedX(step.xa(), step.za(), orientation), step.ya(),
                                    EntityPacketTurns.turnedZ(step.xa(), step.za(), orientation), step.ticks()))
                            .toList(),
                    startImmediately);
        };
    }

    private EntityMotionForms() {
    }
}
