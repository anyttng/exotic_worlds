package com.exoticworlds.engine.net;

import java.util.Optional;
import java.util.function.UnaryOperator;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.phys.Vec3;

final class ClientboundPacketFields {
    static BlockPos getPos(ClientboundOpenSignEditorPacket packet) {
        return packet.pos();
    }

    static ClientboundOpenSignEditorPacket withPos(ClientboundOpenSignEditorPacket packet, BlockPos pos) {
        return new ClientboundOpenSignEditorPacket(pos, packet.slot());
    }

    static Vec3 getOrigin(ClientboundLevelParticlesPacket packet) {
        return new Vec3(packet.x(), packet.y(), packet.z());
    }

    static boolean isOverrideLimiter(ClientboundLevelParticlesPacket packet) {
        return packet.overrideLimiter();
    }

    static ParticleOptions getParticle(ClientboundLevelParticlesPacket packet) {
        return packet.particle();
    }

    static ClientboundLevelParticlesPacket withParticle(ClientboundLevelParticlesPacket packet, ParticleOptions particle,
            Vec3 origin) {
        return new ClientboundLevelParticlesPacket(
                particle, packet.overrideLimiter(), packet.alwaysShow(),
                origin.x, origin.y, origin.z,
                packet.xDist(), packet.yDist(), packet.zDist(),
                packet.xMaxSpeed(), packet.yMaxSpeed(), packet.zMaxSpeed(),
                packet.count(), packet.randomizationType());
    }

    static ClientboundExplodePacket withPositionedParts(ClientboundExplodePacket packet, Vec3 center,
            UnaryOperator<Optional<Vec3>> toClientKnockback, UnaryOperator<ParticleOptions> toClientParticle,
            WeightedList<ExplosionParticleInfo> blockParticles) {
        return new ClientboundExplodePacket(
                center, packet.radius(), packet.blockCount(), toClientKnockback.apply(packet.playerKnockback()),
                toClientParticle.apply(packet.explosionParticle()), packet.explosionSound(),
                blockParticles, packet.playSound());
    }

    private ClientboundPacketFields() {
    }
}
