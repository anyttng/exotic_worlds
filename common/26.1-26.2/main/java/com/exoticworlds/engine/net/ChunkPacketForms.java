package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.exoticworlds.accessors.ChunkPacketCopy;
import com.exoticworlds.accessors.ChunkPacketPosition;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.levelgen.Heightmap;

final class ChunkPacketForms {
    private static final StreamCodec<ByteBuf, byte[]> LIGHT_LAYER_CODEC = ByteBufCodecs.byteArray(DataLayer.SIZE);

    private static final StreamCodec<ByteBuf, Map<Heightmap.Types, long[]>> HEIGHTMAPS_CODEC = ByteBufCodecs.map(
            size -> new EnumMap<>(Heightmap.Types.class), Heightmap.Types.STREAM_CODEC, ByteBufCodecs.LONG_ARRAY);

    private static final StreamCodec<RegistryFriendlyByteBuf, BlockEntityType<?>> BLOCK_ENTITY_TYPE_CODEC =
            ByteBufCodecs.registry(Registries.BLOCK_ENTITY_TYPE);

    static ChunkDataParts toParts(ClientboundLevelChunkPacketData data, RegistryAccess registries) {
        RegistryFriendlyByteBuf sent = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        data.write(sent);
        Map<Heightmap.Types, long[]> heightmaps = HEIGHTMAPS_CODEC.decode(sent);
        byte[] sections = new byte[sent.readVarInt()];
        sent.readBytes(sections);
        int count = ByteBufCodecs.readCount(sent, Integer.MAX_VALUE);
        List<ChunkDataParts.BlockEntityRow> blockEntities = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            blockEntities.add(new ChunkDataParts.BlockEntityRow(sent.readByte(), sent.readShort(),
                    BLOCK_ENTITY_TYPE_CODEC.decode(sent), sent.readNbt()));
        }

        return new ChunkDataParts(heightmaps, sections, blockEntities);
    }

    static ClientboundLevelChunkPacketData toData(ChunkDataParts parts, RegistryAccess registries) {
        RegistryFriendlyByteBuf written = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
        HEIGHTMAPS_CODEC.encode(written, parts.heightmaps());
        written.writeVarInt(parts.sections().length);
        written.writeBytes(parts.sections());
        ByteBufCodecs.writeCount(written, parts.blockEntities().size(), Integer.MAX_VALUE);
        for (ChunkDataParts.BlockEntityRow row : parts.blockEntities()) {
            written.writeByte(row.packedXZ());
            written.writeShort(row.y());
            BLOCK_ENTITY_TYPE_CODEC.encode(written, row.type());
            written.writeNbt(row.tag());
        }

        return new ClientboundLevelChunkPacketData(written, 0, 0);
    }

    static LightDataParts toParts(ClientboundLightUpdatePacketData data) {
        return new LightDataParts(data.getSkyYMask(), data.getBlockYMask(), data.getEmptySkyYMask(),
                data.getEmptyBlockYMask(), data.getSkyUpdates(), data.getBlockUpdates());
    }

    static ClientboundLightUpdatePacketData toData(LightDataParts parts) {
        FriendlyByteBuf written = new FriendlyByteBuf(Unpooled.buffer());
        written.writeBitSet(parts.skyYMask());
        written.writeBitSet(parts.blockYMask());
        written.writeBitSet(parts.emptySkyYMask());
        written.writeBitSet(parts.emptyBlockYMask());
        written.writeCollection(parts.skyUpdates(), LIGHT_LAYER_CODEC);
        written.writeCollection(parts.blockUpdates(), LIGHT_LAYER_CODEC);
        return new ClientboundLightUpdatePacketData(written, 0, 0);
    }

    static ChunkPos getPos(ClientboundLevelChunkWithLightPacket packet) {
        return new ChunkPos(packet.getX(), packet.getZ());
    }

    static ChunkPos getPos(ClientboundLightUpdatePacket packet) {
        return new ChunkPos(packet.getX(), packet.getZ());
    }

    static ClientboundLevelChunkPacketData getChunkData(ClientboundLevelChunkWithLightPacket packet) {
        return packet.getChunkData();
    }

    static ClientboundLightUpdatePacketData getLightData(ClientboundLevelChunkWithLightPacket packet) {
        return packet.getLightData();
    }

    static ClientboundLightUpdatePacketData getLightData(ClientboundLightUpdatePacket packet) {
        return packet.getLightData();
    }

    static Packet<?> movedTo(ClientboundLevelChunkWithLightPacket packet, ChunkPos pos) {
        return movedCopy(packet, pos);
    }

    static Packet<?> movedTo(ClientboundLightUpdatePacket packet, ChunkPos pos) {
        return movedCopy(packet, pos);
    }

    private static Packet<?> movedCopy(Packet<?> packet, ChunkPos pos) {
        Packet<?> copy = ((ChunkPacketCopy) packet).exotic_worlds$copy();
        ChunkPacketPosition accessor = (ChunkPacketPosition) copy;
        accessor.exotic_worlds$setX(pos.x());
        accessor.exotic_worlds$setZ(pos.z());
        return copy;
    }

    static Packet<?> chunkPacket(ChunkPos pos, ClientboundLevelChunkPacketData chunkData,
            ClientboundLightUpdatePacketData lightData, RegistryFriendlyByteBuf buffer) {
        buffer.writeInt(pos.x());
        buffer.writeInt(pos.z());
        chunkData.write(buffer);
        lightData.write(buffer);
        return ClientboundLevelChunkWithLightPacket.STREAM_CODEC.decode(buffer);
    }

    static Packet<?> lightPacket(ChunkPos pos, ClientboundLightUpdatePacketData lightData,
            RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(pos.x());
        buffer.writeVarInt(pos.z());
        lightData.write(buffer);
        return ClientboundLightUpdatePacket.STREAM_CODEC.decode(buffer);
    }

    private ChunkPacketForms() {
    }
}
