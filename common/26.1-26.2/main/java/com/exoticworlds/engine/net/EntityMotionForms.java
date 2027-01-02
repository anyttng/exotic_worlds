package com.exoticworlds.engine.net;

import java.util.function.Function;
import java.util.function.UnaryOperator;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.phys.Vec3;

final class EntityMotionForms {
    static ClientboundEntityPositionSyncPacket movedSync(ClientboundEntityPositionSyncPacket packet,
            UnaryOperator<Vec3> toClient, Function<Vec3, FoldOrientation> orientationAt) {
        PositionMoveRotation values = packet.values();
        Vec3 clientPos = toClient.apply(values.position());
        FoldOrientation orientation = orientationAt.apply(clientPos);
        return new ClientboundEntityPositionSyncPacket(
                packet.id(),
                new PositionMoveRotation(clientPos, orientation.applyToDelta(values.deltaMovement()),
                        orientation.applyToYaw(values.yRot()), values.xRot()),
                packet.onGround());
    }

    static ClientboundMoveVehiclePacket movedVehicle(ClientboundMoveVehiclePacket packet, UnaryOperator<Vec3> toClient,
            Function<Vec3, FoldOrientation> orientationAt) {
        Vec3 clientPos = toClient.apply(packet.position());
        float clientYaw = orientationAt.apply(clientPos).applyToYaw(packet.yRot());
        return new ClientboundMoveVehiclePacket(clientPos, clientYaw, packet.xRot());
    }

    static Packet<?> turnedMove(ClientboundMoveEntityPacket packet, FoldOrientation orientation, byte yaw, byte pitch) {
        short xa = EntityPacketTurns.turnedX(packet.getXa(), packet.getZa(), orientation);
        short za = EntityPacketTurns.turnedZ(packet.getXa(), packet.getZa(), orientation);
        return packet.hasRotation()
                ? new ClientboundMoveEntityPacket.PosRot(packet.entityId, xa, packet.getYa(), za, yaw, pitch,
                        packet.isOnGround())
                : new ClientboundMoveEntityPacket.Pos(packet.entityId, xa, packet.getYa(), za, packet.isOnGround());
    }

    private EntityMotionForms() {
    }
}
