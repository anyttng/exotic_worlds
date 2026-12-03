package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData.BlockEntityInfo;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import net.minecraft.world.level.ChunkPos;

final class ChunkPacketForms {
    static ChunkDataParts toParts(ClientboundLevelChunkPacketData data, RegistryAccess registries) {
        List<ChunkDataParts.BlockEntityRow> blockEntities = new ArrayList<>(data.blockEntitiesData.size());
        for (BlockEntityInfo blockEntity : data.blockEntitiesData) {
            blockEntities.add(new ChunkDataParts.BlockEntityRow(blockEntity.packedXZ(), blockEntity.y(),
                    blockEntity.type(), blockEntity.tag().orElse(null)));
        }

        return new ChunkDataParts(data.getHeightmaps(), data.buffer, blockEntities);
    }

    static ClientboundLevelChunkPacketData toData(ChunkDataParts parts, RegistryAccess registries) {
        List<BlockEntityInfo> blockEntities = new ArrayList<>(parts.blockEntities().size());
        for (ChunkDataParts.BlockEntityRow row : parts.blockEntities()) {
            blockEntities.add(new BlockEntityInfo(row.packedXZ(), row.y(), row.type(), Optional.ofNullable(row.tag())));
        }

        return new ClientboundLevelChunkPacketData(parts.heightmaps(), parts.sections(), blockEntities);
    }

    static LightDataParts toParts(ClientboundLightUpdatePacketData data) {
        return new LightDataParts(data.skyYMask(), data.blockYMask(), data.emptySkyYMask(), data.emptyBlockYMask(),
                data.skyUpdates(), data.blockUpdates());
    }

    static ClientboundLightUpdatePacketData toData(LightDataParts parts) {
        return new ClientboundLightUpdatePacketData(parts.skyYMask(), parts.blockYMask(), parts.emptySkyYMask(),
                parts.emptyBlockYMask(), parts.skyUpdates(), parts.blockUpdates());
    }

    static ChunkPos getPos(ClientboundLevelChunkWithLightPacket packet) {
        return new ChunkPos(packet.x(), packet.z());
    }

    static ChunkPos getPos(ClientboundLightUpdatePacket packet) {
        return new ChunkPos(packet.x(), packet.z());
    }

    static ClientboundLevelChunkPacketData getChunkData(ClientboundLevelChunkWithLightPacket packet) {
        return packet.chunkData();
    }

    static ClientboundLightUpdatePacketData getLightData(ClientboundLevelChunkWithLightPacket packet) {
        return packet.lightData();
    }

    static ClientboundLightUpdatePacketData getLightData(ClientboundLightUpdatePacket packet) {
        return packet.lightData();
    }

    static Packet<?> movedTo(ClientboundLevelChunkWithLightPacket packet, ChunkPos pos) {
        return new ClientboundLevelChunkWithLightPacket(pos.x(), pos.z(), packet.chunkData(), packet.lightData());
    }

    static Packet<?> movedTo(ClientboundLightUpdatePacket packet, ChunkPos pos) {
        return new ClientboundLightUpdatePacket(pos.x(), pos.z(), packet.lightData());
    }

    static Packet<?> chunkPacket(ChunkPos pos, ClientboundLevelChunkPacketData chunkData,
            ClientboundLightUpdatePacketData lightData, RegistryFriendlyByteBuf buffer) {
        return new ClientboundLevelChunkWithLightPacket(pos.x(), pos.z(), chunkData, lightData);
    }

    static Packet<?> lightPacket(ChunkPos pos, ClientboundLightUpdatePacketData lightData,
            RegistryFriendlyByteBuf buffer) {
        return new ClientboundLightUpdatePacket(pos.x(), pos.z(), lightData);
    }

    private ChunkPacketForms() {
    }
}
