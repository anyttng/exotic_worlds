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
        return packet.getPos();
    }

    static ClientboundOpenSignEditorPacket withPos(ClientboundOpenSignEditorPacket packet, BlockPos pos) {
        return new ClientboundOpenSignEditorPacket(pos, packet.isFrontText());
    }

    static Vec3 getOrigin(ClientboundLevelParticlesPacket packet) {
        return new Vec3(packet.getX(), packet.getY(), packet.getZ());
    }

    static boolean isOverrideLimiter(ClientboundLevelParticlesPacket packet) {
        return packet.isOverrideLimiter();
    }

    static ParticleOptions getParticle(ClientboundLevelParticlesPacket packet) {
        return packet.getParticle();
    }

    static ClientboundLevelParticlesPacket withParticle(ClientboundLevelParticlesPacket packet, ParticleOptions particle,
            Vec3 origin) {
        return new ClientboundLevelParticlesPacket(
                particle, packet.isOverrideLimiter(), packet.alwaysShow(),
                origin.x, origin.y, origin.z,
                packet.getXDist(), packet.getYDist(), packet.getZDist(), packet.getMaxSpeed(), packet.getCount());
    }

    static ClientboundExplodePacket withPositionedParts(ClientboundExplodePacket packet, Vec3 center,
            UnaryOperator<Optional<Vec3>> toClientKnockback, UnaryOperator<ParticleOptions> toClientParticle,
            WeightedList<ExplosionParticleInfo> blockParticles) {
        return new ClientboundExplodePacket(
                center, packet.radius(), packet.blockCount(), toClientKnockback.apply(packet.playerKnockback()),
                toClientParticle.apply(packet.explosionParticle()), packet.explosionSound(),
                blockParticles);
    }

    private ClientboundPacketFields() {
    }
}
