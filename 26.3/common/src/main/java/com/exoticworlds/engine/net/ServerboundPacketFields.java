package com.exoticworlds.engine.net;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.phys.BlockHitResult;

final class ServerboundPacketFields {
    static BlockHitResult getHitResult(ServerboundUseItemOnPacket packet) {
        return packet.hitResult();
    }

    static ServerboundUseItemOnPacket withHitResult(ServerboundUseItemOnPacket packet, BlockHitResult hit) {
        return new ServerboundUseItemOnPacket(packet.hand(), hit, packet.sequence());
    }

    static BlockPos getPos(ServerboundSignUpdatePacket packet) {
        return packet.pos();
    }

    static ServerboundSignUpdatePacket withPos(ServerboundSignUpdatePacket packet, BlockPos pos) {
        return new ServerboundSignUpdatePacket(pos, packet.lines(), packet.slot());
    }

    private ServerboundPacketFields() {
    }
}
