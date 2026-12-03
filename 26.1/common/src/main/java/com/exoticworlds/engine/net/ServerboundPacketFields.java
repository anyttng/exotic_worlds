package com.exoticworlds.engine.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ServerboundPacketFields {
    static BlockHitResult getHitResult(ServerboundUseItemOnPacket packet) {
        return packet.getHitResult();
    }

    static ServerboundUseItemOnPacket withHitResult(ServerboundUseItemOnPacket packet, BlockHitResult hit) {
        return new ServerboundUseItemOnPacket(packet.getHand(), hit, packet.getSequence());
    }

    static BlockPos getPos(ServerboundSignUpdatePacket packet) {
        return packet.getPos();
    }

    static ServerboundSignUpdatePacket withPos(ServerboundSignUpdatePacket packet, BlockPos pos) {
        String[] lines = packet.getLines();
        return new ServerboundSignUpdatePacket(pos, packet.isFrontText(), lines[0], lines[1], lines[2], lines[3]);
    }

    public static Vec3 getVehiclePosition(ServerboundMoveVehiclePacket packet) {
        return packet.position();
    }

    private ServerboundPacketFields() {
    }
}
