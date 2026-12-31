package com.exoticworlds.engine.net;

import static com.exoticworlds.compat.CompatFoldFixture.PER_AXIS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.engine.seam.ClientPosition;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import io.netty.buffer.Unpooled;
import jp.aquafactory.apprenticecodex.item.psychicdrivegauntlets.PsychicDriveGauntletsArm;
import jp.aquafactory.apprenticecodex.item.psychicdrivegauntlets.PsychicDriveGauntletsEffect;
import jp.aquafactory.apprenticecodex.item.psychicdrivegauntlets.PsychicDriveGauntletsSelection;
import jp.aquafactory.apprenticecodex.network.packet.FlySwatterTrailPacket;
import jp.aquafactory.apprenticecodex.network.packet.LightningArrowImpactPacket;
import jp.aquafactory.apprenticecodex.network.packet.LockOnRayTrailPacket;
import jp.aquafactory.apprenticecodex.network.packet.PsychicDriveGauntletsEffectPacket;
import jp.aquafactory.apprenticecodex.network.packet.SyncManaManeuverGearJumpPacket;
import jp.aquafactory.apprenticecodex.network.packet.SyncMantleDashPacket;
import jp.aquafactory.apprenticecodex.network.packet.SyncMantlePacket;
import jp.aquafactory.apprenticecodex.network.packet.SyncPsychicDriveGauntletsPacket;
import jp.aquafactory.apprenticecodex.network.packet.SyncQuickBlinkPacket;
import jp.aquafactory.apprenticecodex.spell.lockonray.LockOnRayCurve;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

class ApprenticeCodexPayloadTranslationTest {
    private static final RegistryAccess.Frozen REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static final int VIEW_DISTANCE = 16;

    private static final double PAST_THE_EAST_BOUND = 300.0;
    private static final double PLAYER_Z = 8.0;

    private static final Vec3 SERVER_POINT = new Vec3(-200.5, 64.0, 8.5);
    private static final Vec3 SERVER_END = new Vec3(-190.5, 70.0, 8.5);
    private static final Vec3 CLIENT_POINT = new Vec3(311.5, 64.0, 8.5);
    private static final Vec3 CLIENT_END = new Vec3(321.5, 70.0, 8.5);
    private static final Vec3 DIRECTION = new Vec3(0.6, 0.0, 0.8);
    private static final Vec3 VELOCITY = new Vec3(1.2, 0.4, -0.9);
    private static final Vec3 TANGENT = new Vec3(4.0, 2.0, -3.0);

    private static final int ENTITY_ID = 7;
    private static final UUID PLAYER = new UUID(1L, 2L);

    private static final String APPRENTICE_NAMESPACE = "apprenticecodex";
    private static final String POSITIONS_FILE =
            "data/" + ExoticWorlds.MODID + "/" + PositionRows.DIRECTORY + "/" + PositionRows.FILE_NAME + ".json";

    private static final Map<ResourceLocation, Class<?>> DIRECTION_PAYLOADS = Map.of(
            SyncQuickBlinkPacket.TYPE.id(), SyncQuickBlinkPacket.class,
            SyncMantlePacket.TYPE.id(), SyncMantlePacket.class,
            SyncMantleDashPacket.TYPE.id(), SyncMantleDashPacket.class,
            SyncManaManeuverGearJumpPacket.TYPE.id(), SyncManaManeuverGearJumpPacket.class,
            LightningArrowImpactPacket.TYPE.id(), LightningArrowImpactPacket.class,
            FlySwatterTrailPacket.TYPE.id(), FlySwatterTrailPacket.class,
            LockOnRayTrailPacket.TYPE.id(), LockOnRayTrailPacket.class,
            PsychicDriveGauntletsEffectPacket.TYPE.id(), PsychicDriveGauntletsEffectPacket.class,
            SyncPsychicDriveGauntletsPacket.TYPE.id(), SyncPsychicDriveGauntletsPacket.class);

    private static Map<ResourceLocation, Map<String, RecordPayloadFold.ComponentRole>> apprenticeRows;

    @BeforeAll
    static void declareTheShippedApprenticeRows() throws IOException {
        apprenticeRows = shippedPayloadRows().entrySet().stream()
                .filter(row -> row.getKey().getNamespace().equals(APPRENTICE_NAMESPACE))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        RecordPayloadFold.declare(Set.of(), apprenticeRows);
    }

    @AfterAll
    static void forgetTheDeclaredRows() {
        RecordPayloadFold.declare(Set.of(), Map.of());
    }

    @Test
    void everyDirectionPayloadHasARowNamingOnlyComponentsItsRecordDeclares() {
        assertEquals(DIRECTION_PAYLOADS.keySet(), apprenticeRows.keySet());
        DIRECTION_PAYLOADS.forEach((id, type) -> assertDeclared(type, apprenticeRows.get(id), id + ":"));
    }

    @Test
    void theBlinkDirectionsReachTheClientAsSent() {
        SyncQuickBlinkPacket quickBlink = new SyncQuickBlinkPacket(ENTITY_ID, 100L, 3L, DIRECTION);
        assertEquals(quickBlink, seated(quickBlink));

        SyncMantlePacket mantle =
                new SyncMantlePacket(ENTITY_ID, true, 50, 100, false, false, true, 4L, true, 100L, 5L, DIRECTION);
        assertEquals(mantle, seated(mantle));
    }

    @Test
    void theDashAndWallJumpVelocitiesReachTheClientAsSent() {
        SyncMantleDashPacket dash = new SyncMantleDashPacket(ENTITY_ID, 1, 2, false, 200L, 6L, VELOCITY);
        assertEquals(dash, seated(dash));

        SyncManaManeuverGearJumpPacket jump = new SyncManaManeuverGearJumpPacket(VELOCITY);
        assertEquals(jump, seated(jump));
    }

    @Test
    void theLightningArrowImpactSeatsAndKeepsItsIncomingDirection() {
        assertEquals(new LightningArrowImpactPacket(CLIENT_POINT, DIRECTION, true),
                seated(new LightningArrowImpactPacket(SERVER_POINT, DIRECTION, true)));
    }

    @Test
    void theTrailEndsSeatAndTheirTangentsStay() {
        LockOnRayCurve serverCurve = new LockOnRayCurve(SERVER_POINT, SERVER_END, TANGENT, TANGENT.reverse());
        LockOnRayCurve clientCurve = new LockOnRayCurve(CLIENT_POINT, CLIENT_END, TANGENT, TANGENT.reverse());

        assertEquals(new FlySwatterTrailPacket(clientCurve), seated(new FlySwatterTrailPacket(serverCurve)));
        assertEquals(new LockOnRayTrailPacket(clientCurve), seated(new LockOnRayTrailPacket(serverCurve)));
    }

    @Test
    void thePsychicDriveEffectSeatsAndKeepsItsDirection() {
        assertEquals(new PsychicDriveGauntletsEffectPacket(PLAYER, effectAt(CLIENT_POINT)),
                seated(new PsychicDriveGauntletsEffectPacket(PLAYER, effectAt(SERVER_POINT))));
    }

    @Test
    void thePsychicDriveArmsSeatAndKeepTheirReturnSide() {
        assertEquals(armsAt(CLIENT_POINT, CLIENT_END), seated(armsAt(SERVER_POINT, SERVER_END)));
    }

    private static PsychicDriveGauntletsEffect effectAt(Vec3 position) {
        return new PsychicDriveGauntletsEffect(true, PsychicDriveGauntletsEffect.Kind.IMPACT, position, DIRECTION, 1.0F);
    }

    private static SyncPsychicDriveGauntletsPacket armsAt(Vec3 position, Vec3 destination) {
        PsychicDriveGauntletsArm.MotionData motion =
                new PsychicDriveGauntletsArm.MotionData(10.0, destination, position, DIRECTION, 1.0F, 0.0F);
        PsychicDriveGauntletsArm.Snapshot right = new PsychicDriveGauntletsArm.Snapshot(
                PsychicDriveGauntletsArm.Phase.RETURNING, position, 0.0F, 0.0F, 1.0F, position, destination, 10L,
                12L, 1.0F, 11L, 0.5F, PsychicDriveGauntletsArm.Impact.BLOCK, 11L, 0, motion);
        PsychicDriveGauntletsArm.Snapshot left = new PsychicDriveGauntletsArm.Snapshot(
                PsychicDriveGauntletsArm.Phase.FOLLOW_THROUGH, destination, 0.0F, 0.0F, 1.0F, position, destination,
                10L, 12L, 1.0F, 11L, 0.5F, PsychicDriveGauntletsArm.Impact.ENTITY, 11L, 0, motion);
        return new SyncPsychicDriveGauntletsPacket(PLAYER, false, right, left, PsychicDriveGauntletsSelection.Mode.DRAWN);
    }

    private static void assertDeclared(Class<?> type, Map<String, RecordPayloadFold.ComponentRole> row, String path) {
        Map<String, RecordComponent> components = Arrays.stream(type.getRecordComponents())
                .collect(Collectors.toMap(RecordComponent::getName, component -> component));
        row.forEach((name, role) -> {
            RecordComponent component = components.get(name);
            assertNotNull(component, path + name + " is not a component of " + type.getName());
            if (role instanceof RecordPayloadFold.ComponentRole.Nested nested) {
                assertDeclared(component.getType(), nested.components(), path + name + ".");
            }
        });
    }

    private static CustomPacketPayload seated(CustomPacketPayload payload) {
        ClientPosition mirror = new ClientPosition();
        mirror.rebase(PAST_THE_EAST_BOUND, PLAYER_Z, Level.OVERWORLD, null, PER_AXIS);
        TranslationContext context = new TranslationContext(PER_AXIS, mirror,
                ApprenticeCodexPayloadTranslationTest::buffer, Level.OVERWORLD, VIEW_DISTANCE, VIEW_DISTANCE,
                entityId -> null, entityId -> null, () -> {}, false);
        ClientboundCustomPayloadPacket sent = new ClientboundCustomPayloadPacket(payload);
        return ((ClientboundCustomPayloadPacket) PacketTranslator.toClient(sent, context)).payload();
    }

    private static Map<ResourceLocation, Map<String, RecordPayloadFold.ComponentRole>> shippedPayloadRows()
            throws IOException {
        try (InputStream stream =
                ApprenticeCodexPayloadTranslationTest.class.getClassLoader().getResourceAsStream(POSITIONS_FILE)) {
            assertNotNull(stream, POSITIONS_FILE + " is not on the test classpath");
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return PositionRows.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow().payloads();
            }
        }
    }

    private static RegistryFriendlyByteBuf buffer(int capacityBytes) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(capacityBytes), REGISTRIES);
    }
}
