package com.exoticworlds.engine.net;

import static com.exoticworlds.engine.net.PacketTranslatorFixture.FOLD;
import static com.exoticworlds.engine.net.PacketTranslatorFixture.MIRROR_X;
import static com.exoticworlds.engine.net.PacketTranslatorFixture.MIRROR_Z;
import static com.exoticworlds.engine.net.PacketTranslatorFixture.REGISTRIES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;

import com.mojang.serialization.Lifecycle;

import io.netty.buffer.Unpooled;

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

class ChunkSeatTest {
    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(CuboidAtlas.of(16, 16, 16, 0, 0));
    private static final double ON_TOP_BY_THE_WEST_VERTEX_X = 258.0;
    private static final double ON_TOP_BY_THE_WEST_VERTEX_Z = 250.0;
    private static final ChunkPos WEST_BY_THE_VERTEX = new ChunkPos(15, 16);
    private static final int CUBOID_VIEW_DISTANCE_CHUNKS = 4;
    private static final int TORUS_VIEW_DISTANCE_CHUNKS = 16;
    private static final RegistryAccess TURNING_REGISTRIES = new RegistryAccess.ImmutableRegistryAccess(List.of(biomes()));

    private static RegistryFriendlyByteBuf turningBuffer(int capacity) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(capacity), TURNING_REGISTRIES);
    }

    private static MappedRegistry<Biome> biomes() {
        MappedRegistry<Biome> registry = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        registry.register(Biomes.PLAINS, VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME)
                .getOrThrow(Biomes.PLAINS).value(), RegistrationInfo.BUILT_IN);
        registry.freeze();
        return registry;
    }

    private static TranslationContext cuboidContext(boolean isSendingChunkSeats) {
        ClientPosition receiver = new ClientPosition();
        receiver.rebase(ON_TOP_BY_THE_WEST_VERTEX_X, ON_TOP_BY_THE_WEST_VERTEX_Z, Level.OVERWORLD, null, CUBOID);
        return new TranslationContext(CUBOID, receiver, ChunkSeatTest::turningBuffer, Level.OVERWORLD,
                CUBOID_VIEW_DISTANCE_CHUNKS,
                CUBOID_VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, new SeatPass(),
                isSendingChunkSeats);
    }

    private static TranslationContext seatedContextHoldingNothing() {
        TranslationContext context = cuboidContext(true);
        ClientPosition receiver = context.clientPosition();
        ChunkPos center = receiver.getAnchorChunk();
        receiver.getSeats().reseat(receiver, CUBOID, SeatSync.aroundOf(receiver, CUBOID, center,
                CUBOID_VIEW_DISTANCE_CHUNKS, ChunkTrackingView.of(center, CUBOID_VIEW_DISTANCE_CHUNKS)));
        return context;
    }

    private static ClientboundBlockUpdatePacket blockUpdateIn(ChunkPos chunk) {
        return new ClientboundBlockUpdatePacket(chunk.getWorldPosition(), Blocks.STONE.defaultBlockState());
    }

    private static TranslationContext torusContext() {
        ClientPosition receiver = new ClientPosition();
        receiver.rebase(MIRROR_X, MIRROR_Z, Level.OVERWORLD, null, FOLD);
        return new TranslationContext(FOLD, receiver, ChunkSeatTest::turningBuffer, Level.OVERWORLD,
                TORUS_VIEW_DISTANCE_CHUNKS,
                TORUS_VIEW_DISTANCE_CHUNKS, entityId -> null, entityId -> null, () -> {}, new SeatPass(), true);
    }

    private static ClientboundLevelChunkWithLightPacket levelChunk(ChunkPos pos) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), REGISTRIES);
        buf.writeInt(pos.x);
        buf.writeInt(pos.z);
        buf.writeNbt(new CompoundTag());
        buf.writeVarInt(0);
        buf.writeVarInt(0);
        writeEmptyLightData(buf);
        return ClientboundLevelChunkWithLightPacket.STREAM_CODEC.decode(buf);
    }

    private static void writeEmptyLightData(FriendlyByteBuf buf) {
        buf.writeBitSet(new BitSet());
        buf.writeBitSet(new BitSet());
        buf.writeBitSet(new BitSet());
        buf.writeBitSet(new BitSet());
        buf.writeVarInt(0);
        buf.writeVarInt(0);
    }

    private static List<Object> sent(Packet<?> packet) {
        List<Packet<?>> packets = new ArrayList<>();
        if (packet instanceof ClientboundBundlePacket bundle) {
            bundle.subPackets().forEach(packets::add);
        } else {
            packets.add(packet);
        }

        List<Object> sent = new ArrayList<>();
        for (Packet<?> sub : packets) {
            sent.add(switch (sub) {
                case ClientboundLevelChunkWithLightPacket chunk -> "chunk " + new ChunkPos(chunk.getX(), chunk.getZ());
                case ClientboundCustomPayloadPacket custom -> custom.payload();
                default -> sub;
            });
        }

        return sent;
    }

    @Test
    void aTurnedChunkGoesOutBehindTheSeatItWasPlacedBy() {
        DeckTransformation move = cuboidContext(false).toClientMove(WEST_BY_THE_VERTEX, ChunkTraffic.CHUNK_DATA);
        ChunkPos client = move.apply(WEST_BY_THE_VERTEX);
        assertFalse(move.getOrientation().isIdentity(), "the rig seats West upright and proves nothing about a turn");

        assertEquals(List.of(
                        new ChunkSeatPayload(client.toLong(), WEST_BY_THE_VERTEX.toLong(), move.getOrientation().inverse()),
                        "chunk " + client,
                        new ChunkSeatPayload(WEST_BY_THE_VERTEX.toLong(), WEST_BY_THE_VERTEX.toLong(), FoldOrientation.IDENTITY),
                        "chunk " + WEST_BY_THE_VERTEX),
                sent(PacketTranslator.toClient(levelChunk(WEST_BY_THE_VERTEX), cuboidContext(true))),
                "the chunk past Top's west side did not go out behind its canonical chunk and turn at both seats");
    }

    @Test
    void aClientWithoutTheChannelGetsTheChunkAlone() {
        DeckTransformation move = cuboidContext(false).toClientMove(WEST_BY_THE_VERTEX, ChunkTraffic.CHUNK_DATA);
        assertEquals(List.of("chunk " + move.apply(WEST_BY_THE_VERTEX), "chunk " + WEST_BY_THE_VERTEX),
                sent(PacketTranslator.toClient(levelChunk(WEST_BY_THE_VERTEX), cuboidContext(false))),
                "a client without the mod was sent a seat");
    }

    @Test
    void anUprightWorldSendsNoSeat() {
        Packet<?> translated = PacketTranslator.toClient(levelChunk(new ChunkPos(2, 3)), torusContext());
        assertEquals(1, sent(translated).size(), "a torus sent a seat beside its chunk");
    }

    @Test
    void aPacketForAChunkThatStandsNowhereIsNotSent() {
        TranslationContext context = seatedContextHoldingNothing();
        for (Packet<?> packet : List.of(blockUpdateIn(WEST_BY_THE_VERTEX),
                new ClientboundForgetLevelChunkPacket(WEST_BY_THE_VERTEX))) {
            assertTrue(EmptiedPackets.isEmptied(packet, PacketTranslator.toClient(packet, context)),
                    packet + " would go out as an empty bundle");
        }
    }

    @Test
    void aBundleOfSuchPacketsIsNotSent() {
        ClientboundBundlePacket bundle = new ClientboundBundlePacket(List.of(blockUpdateIn(WEST_BY_THE_VERTEX)));
        assertTrue(EmptiedPackets.isEmptied(bundle,
                PacketTranslator.toClient(bundle, seatedContextHoldingNothing())), "a bundle emptied by us would go out");
    }

    @Test
    void anEmptyBundleOfTheGameAndAPacketThatStandsAreSent() {
        ClientboundBundlePacket empty = new ClientboundBundlePacket(List.of());
        assertFalse(EmptiedPackets.isEmptied(empty, PacketTranslator.toClient(empty, seatedContextHoldingNothing())),
                "a bundle that arrived empty was held back");

        Packet<?> update = blockUpdateIn(WEST_BY_THE_VERTEX);
        assertFalse(EmptiedPackets.isEmptied(update, PacketTranslator.toClient(update, cuboidContext(true))),
                "an update for a chunk the client has was held back");
    }
}
