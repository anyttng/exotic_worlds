package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.engine.seam.ClientPosition;
import com.google.gson.JsonParser;
import com.lycoris.loconautics.network.packets.train.PlaceStoredTrainPacket;
import com.lycoris.loconautics.network.packets.train.RelocatePreviewPacket;
import com.lycoris.loconautics.network.packets.train.SableTrainRelocatePacket;
import com.lycoris.loconautics.trainphysics.rail.RailPick;
import com.mojang.serialization.JsonOps;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class LoconauticsPayloadRowsTest {
    private static final RegistryAccess.Frozen REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final WorldFold EDGE_AT_ZERO =
            WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(0, 32, 0, 32)));
    private static final int VIEW_DISTANCE = 8;
    private static final Vec3 LOOK_PAST_ZERO = new Vec3(-0.6, 0.0, -0.8);
    private static final RailPick PICKED_PAST_THE_EDGE = new RailPick(new BlockPos(-3, 64, 8), false, null);
    private static final RailPick PICKED_ON_THE_SERVER = new RailPick(new BlockPos(509, 64, 8), false, null);
    private static final UUID TRAIN = new UUID(1L, 2L);

    private static final String POSITIONS_FILE =
            "data/" + ExoticWorlds.MODID + "/" + PositionRows.DIRECTORY + "/" + PositionRows.FILE_NAME + ".json";

    @BeforeAll
    static void declareTheShippedRows() throws IOException {
        try (InputStream stream =
                LoconauticsPayloadRowsTest.class.getClassLoader().getResourceAsStream(POSITIONS_FILE)) {
            assertNotNull(stream, POSITIONS_FILE + " is not on the test classpath");
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                PositionRows rows = PositionRows.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
                RecordPayloadFold.declare(rows.deny(), rows.payloads());
            }
        }
    }

    @AfterAll
    static void forgetTheDeclaredRows() {
        RecordPayloadFold.declare(Set.of(), Map.of());
    }

    @Test
    void aStoredTrainIsPlacedAlongTheLookAsSent() {
        assertEquals(new PlaceStoredTrainPacket(PICKED_ON_THE_SERVER, LOOK_PAST_ZERO, false),
                received(new PlaceStoredTrainPacket(PICKED_PAST_THE_EDGE, LOOK_PAST_ZERO, false)));
    }

    @Test
    void theRelocationPreviewKeepsTheLookAsSent() {
        assertEquals(new RelocatePreviewPacket(false, false, TRAIN, PICKED_ON_THE_SERVER, LOOK_PAST_ZERO),
                received(new RelocatePreviewPacket(false, false, TRAIN, PICKED_PAST_THE_EDGE, LOOK_PAST_ZERO)));
    }

    @Test
    void aTrainIsRelocatedAlongTheLookAsSent() {
        assertEquals(new SableTrainRelocatePacket(TRAIN, PICKED_ON_THE_SERVER, LOOK_PAST_ZERO),
                received(new SableTrainRelocatePacket(TRAIN, PICKED_PAST_THE_EDGE, LOOK_PAST_ZERO)));
    }

    private static CustomPacketPayload received(CustomPacketPayload payload) {
        ClientPosition mirror = new ClientPosition();
        mirror.rebase(PICKED_PAST_THE_EDGE.pos().getX(), PICKED_PAST_THE_EDGE.pos().getZ(), Level.OVERWORLD, null,
                EDGE_AT_ZERO);
        TranslationContext context = new TranslationContext(EDGE_AT_ZERO, mirror, LoconauticsPayloadRowsTest::buffer,
                Level.OVERWORLD, VIEW_DISTANCE, VIEW_DISTANCE, entityId -> null, entityId -> null, () -> {}, false);
        ServerboundCustomPayloadPacket sent = new ServerboundCustomPayloadPacket(payload);
        return ((ServerboundCustomPayloadPacket) PacketTranslator.toServer(sent, context)).payload();
    }

    private static RegistryFriendlyByteBuf buffer(int capacityBytes) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(capacityBytes), REGISTRIES);
    }
}
